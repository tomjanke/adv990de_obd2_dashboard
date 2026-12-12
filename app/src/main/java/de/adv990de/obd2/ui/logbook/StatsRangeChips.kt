package de.adv990de.obd2.ui.logbook

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.components.appFilterChipBorder
import de.adv990de.obd2.logbook.StatsRange
import de.adv990de.obd2.ui.theme.PreviewTheme

internal fun statsRangeTestTag(range: StatsRange) = "logbook_range_${range.name}"

/** Die Beschriftung des Chips eines Zeitraums; fuer „alle Werte“ gibt es keinen Chip. */
@StringRes
internal fun StatsRange.labelRes(): Int = when (this) {
    StatsRange.MONTHS_6 -> R.string.logbook_range_6m
    StatsRange.YEAR_1 -> R.string.logbook_range_1y
    StatsRange.YEARS_2 -> R.string.logbook_range_2y
    StatsRange.ALL -> R.string.logbook_range_all
}

/**
 * Die Wahl des Zeitraums der Auswertung: 6 Monate, 1 Jahr, 2 Jahre. Nichts gewaehlt heisst alle Werte; ein Tipp auf den gewaehlten Chip hebt die Wahl auf ([onTap] bekommt immer den getippten
 * Zeitraum, die Entscheidung trifft der Zustand). Chips mindestens 56 dp hoch wie die Filterchips der Liste.
 */
@Composable
internal fun StatsRangeChips(selected: StatsRange, onTap: (StatsRange) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatsRange.CHOICES.forEach { range ->
            FilterChip(
                selected = range == selected,
                border = appFilterChipBorder(selected = range == selected),
                onClick = { onTap(range) },
                label = { Text(stringResource(range.labelRes())) },
                modifier = Modifier.heightIn(min = 56.dp).testTag(statsRangeTestTag(range)),
            )
        }
    }
}

@Preview(name = "Range chips (light)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewStatsRangeChipsLight() = PreviewTheme(dark = false) { StatsRangeChips(StatsRange.YEAR_1, onTap = {}) }

@Preview(name = "Range chips (dark)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewStatsRangeChipsDark() = PreviewTheme(dark = true) { StatsRangeChips(StatsRange.ALL, onTap = {}) }
