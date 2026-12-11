package de.adv990de.obd2.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.ui.theme.PreviewTheme

/** Glove-friendly touch size of the segments (CLAUDE.md design principle 4). */
private val SegmentMinHeight = 56.dp

/**
 * Der gemeinsame Umschalter der Reiter-Seiten (Fahrzeug, Fahrten, ...): eine Zeile Segmente, eines je Option. Segmente >= 56 dp, die
 * Mindesthoehe sitzt an JEDEM Segment (die Zeile allein dehnt sie nicht). Er kennt keine Bereiche der App: Beschriftung, Test-Tag und
 * Auswahl kommen vom Aufrufer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> SectionSwitch(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    testTag: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                modifier = Modifier.heightIn(min = SegmentMinHeight).testTag(testTag(option)),
            ) {
                Text(label(option))
            }
        }
    }
}

// region — Previews

private enum class PreviewSection(val label: String) {
    First("Trips"),
    Second("Current"),
    Third("History"),
    Fourth("Logbook"),
}

@Composable
private fun SectionSwitchPreviewContent(selected: PreviewSection) {
    SectionSwitch(
        options = PreviewSection.entries,
        selected = selected,
        label = { it.label },
        testTag = { "preview_section_${it.name}" },
        onSelect = {},
    )
}

@Preview(name = "SectionSwitch · first selected (light)", showBackground = true)
@Composable
private fun PreviewSectionSwitchLight() {
    PreviewTheme(dark = false) { SectionSwitchPreviewContent(PreviewSection.First) }
}

@Preview(name = "SectionSwitch · third selected (dark)", showBackground = true)
@Composable
private fun PreviewSectionSwitchDark() {
    PreviewTheme(dark = true) { SectionSwitchPreviewContent(PreviewSection.Third) }
}

// endregion
