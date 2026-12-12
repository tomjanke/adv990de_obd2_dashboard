package de.adv990de.obd2.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SingleChoiceSegmentedButtonRowScope
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.adv990de.obd2.ui.theme.SquareCorners
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.ui.theme.MIN_TOUCH_TARGET
import de.adv990de.obd2.ui.theme.PreviewTheme

/**
 * Das eine Segment der App (Cockpit-Pro, Phase 2): eckig statt gerundet ([SquareCorners] als `baseShape`: die
 * Segmente nehmen ihre Form nicht aus dem Theme), **ohne Haekchen** (leerer `icon`-Slot; allein die Fuellung des
 * gewaehlten Segments zeigt die Auswahl, Entscheidung des Nutzers 2026-12-12) und mindestens [MIN_TOUCH_TARGET]
 * hoch (die Mindesthoehe muss an JEDEM Segment sitzen, nicht an der Zeile). Rahmen und Farben sind die von Material
 * (Rahmen `outline`, gewaehlt `secondaryContainer`). Dokumentierte M3-Abweichung (CLAUDE.md).
 *
 * @param index Position des Segments in der Zeile, [count] ihre Segmentzahl (bestimmen, welche Seiten Rand teilen).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleChoiceSegmentedButtonRowScope.AppSegmentedButton(
    selected: Boolean,
    onClick: () -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = SegmentedButtonDefaults.ContentPadding,
    label: @Composable () -> Unit,
) {
    SegmentedButton(
        selected = selected,
        onClick = onClick,
        shape = SegmentedButtonDefaults.itemShape(index = index, count = count, baseShape = SquareCorners),
        modifier = modifier.heightIn(min = MIN_TOUCH_TARGET),
        enabled = enabled,
        contentPadding = contentPadding,
        icon = {},
        label = label,
    )
}

// region — Previews

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppSegmentedButtonPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.surface) {
        val labels = listOf("Aktuell", "Historie", "Logbuch", "Info")
        SingleChoiceSegmentedButtonRow(Modifier.padding(16.dp)) {
            labels.forEachIndexed { index, label ->
                AppSegmentedButton(selected = index == 1, onClick = {}, index = index, count = labels.size) { Text(label) }
            }
        }
    }
}

@Preview(name = "AppSegmentedButton · light", showBackground = true, widthDp = 420)
@Composable
private fun PreviewAppSegmentedButtonLight() = PreviewTheme(dark = false) { AppSegmentedButtonPreviewContent() }

@Preview(name = "AppSegmentedButton · dark (blue)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewAppSegmentedButtonDark() = PreviewTheme(dark = true) { AppSegmentedButtonPreviewContent() }

// endregion
