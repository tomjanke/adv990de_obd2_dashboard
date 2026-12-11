package de.adv990de.obd2.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource

/**
 * Eine Zeile der Einstellungsseite: [id] hat die Form `<kategorie>.<name>` (z. B. `display.gps_speed`), ist je Seite eindeutig und dient
 * als `LazyColumn`-Schlüssel; [content] ist die Zeile samt ihrer Trennlinie. Die Kategorien liefern ihre Zeilen als Liste
 * (`connectionRows`, `displayRows`, `alarmRows`, `recordingRows`, `vehicleRows`, `infoRows`) — bedingte Zeilen fehlen in der Liste, solange ihre Bedingung nicht gilt.
 */
internal class SettingsRow(val id: String, val content: @Composable () -> Unit)

/**
 * Setzt eine Kategorie in eine `LazyColumn`: die Gruppenüberschrift, dann ihre [rows] mit der Zeilen-Id als Schlüssel.
 * Die Zeile mit der Id [highlightedRowId] (Sprung aus der Suche) liegt auf `secondaryContainer`.
 */
internal fun LazyListScope.settingsCategory(category: SettingsCategory, rows: List<SettingsRow>, highlightedRowId: String? = null) {
    item(key = "category.${category.name}") { SettingsGroupHeader(stringResource(category.titleRes)) }
    settingsRowItems(rows, highlightedRowId)
}

/** Die Zeilen einer Kategorie als Einträge der `LazyColumn` (Schlüssel = Zeilen-Id), die Zeile [highlightedRowId] markiert. */
internal fun LazyListScope.settingsRowItems(rows: List<SettingsRow>, highlightedRowId: String?) {
    items(rows, key = { it.id }) { row -> SettingsRowItem(row, highlighted = row.id == highlightedRowId) }
}

/**
 * Eine Zeile samt Markierung. Immer in einer `Column` (eine Zeile kann Inhalt und Trennlinie als zwei Wurzeln liefern, die die `LazyColumn` untereinander setzt;
 * eine `Box` legte sie übereinander) — so wechselt die Markierung nur den Modifier, nicht die Struktur, und der Zustand der Zeile bleibt erhalten.
 */
@Composable
private fun SettingsRowItem(row: SettingsRow, highlighted: Boolean) {
    val highlight = if (highlighted) Modifier.background(MaterialTheme.colorScheme.secondaryContainer).testTag(SETTINGS_HIGHLIGHT_TEST_TAG) else Modifier
    Column(Modifier.fillMaxWidth().then(highlight)) { row.content() }
}

/**
 * Der Index des `LazyColumn`-Eintrags der Zeile [rowId] in der Detailliste von [category], oder `null`, wenn die Zeile fehlt (bedingte Zeilen fehlen, solange
 * ihre Bedingung nicht gilt). Vor den Zeilen stehen der Verbindungsfehler (nur in Verbindung, nur mit Fehler) und die Kategorieüberschrift ([showHeader], nur im breiten Layout).
 */
internal fun settingsDetailItemIndex(
    category: SettingsCategory,
    rows: List<SettingsRow>,
    rowId: String,
    hasConnectionError: Boolean,
    showHeader: Boolean,
): Int? {
    val position = rows.indexOfFirst { it.id == rowId }
    if (position < 0) return null
    val leading = (if (category == SettingsCategory.Connection && hasConnectionError) 1 else 0) + (if (showHeader) 1 else 0)
    return leading + position
}
