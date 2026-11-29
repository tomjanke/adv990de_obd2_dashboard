package de.adv990de.obd2.data

import de.adv990de.obd2.logbook.StatsRange
import de.adv990de.obd2.logbook.toggleStatsRange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Der gewaehlte Zeitraum der Auswertung, **nur im Speicher** (Entscheidung des Nutzers 2026-11-30: gemerkt, bis die App endet, danach wieder alle Werte). Ein `@Singleton`, weil das Logbuch und
 * die Detailseiten der Auswertung zwei Bildschirme mit je eigenem ViewModel sind und dieselbe Wahl zeigen.
 */
@Singleton
class LogbookStatsRange @Inject constructor() {
    private val _range = MutableStateFlow(StatsRange.ALL)
    val range: StateFlow<StatsRange> = _range.asStateFlow()

    /** Ein Tipp auf einen Chip: waehlt den Zeitraum, oder hebt die Wahl auf, wenn er schon gewaehlt ist. */
    fun tap(tapped: StatsRange) {
        _range.update { toggleStatsRange(it, tapped) }
    }
}
