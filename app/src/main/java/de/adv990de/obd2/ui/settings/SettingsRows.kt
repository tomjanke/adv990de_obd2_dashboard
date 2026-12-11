package de.adv990de.obd2.ui.settings

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Eine Zeile der Einstellungsseite: [id] hat die Form `<kategorie>.<name>` (z. B. `display.gps_speed`), ist je Seite eindeutig und dient
 * als `LazyColumn`-Schlüssel; [content] ist die Zeile samt ihrer Trennlinie. Die Kategorien liefern ihre Zeilen als Liste
 * (`connectionRows`, `displayRows`, `alarmRows`, `recordingRows`, `vehicleRows`, `infoRows`) — bedingte Zeilen fehlen in der Liste, solange ihre Bedingung nicht gilt.
 */
internal class SettingsRow(val id: String, val content: @Composable () -> Unit)

/** Setzt eine Kategorie in eine `LazyColumn`: die Gruppenüberschrift, dann ihre [rows] mit der Zeilen-Id als Schlüssel. */
internal fun LazyListScope.settingsCategory(category: SettingsCategory, rows: List<SettingsRow>) {
    item(key = "category.${category.name}") { SettingsGroupHeader(stringResource(category.titleRes)) }
    items(rows, key = { it.id }) { it.content() }
}
