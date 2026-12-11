package de.adv990de.obd2.ui.settings

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue

/**
 * Der gemerkte Zustand der Einstellungsseite an **einer** Stelle: welche Kategorie gewählt ist und ob im schmalen Layout deren Detail offen ist.
 * Er überlebt eine Drehung ([Saver]) und gilt für beide Layouts — Detail offen im Hochformat, dann Querformat zeigt dieselbe Kategorie rechts,
 * zurück ins Hochformat zeigt wieder das Detail. Das Detail ist Zustand im Host, keine Navigationsroute (der Reiter „Mehr“ kennt nur Routen).
 */
@Stable
internal class SettingsHostState(selected: SettingsCategory, detailOpen: Boolean) {
    var selected: SettingsCategory by mutableStateOf(selected)
        private set
    var detailOpen: Boolean by mutableStateOf(detailOpen)
        private set

    /** Ein Tipp auf eine Kategorie: im breiten Layout wechselt die rechte Spalte, im schmalen öffnet sich das Detail. */
    fun choose(category: SettingsCategory, layout: SettingsLayout) {
        selected = category
        if (layout == SettingsLayout.Compact) detailOpen = true
    }

    fun closeDetail() {
        detailOpen = false
    }

    companion object {
        val Saver: Saver<SettingsHostState, Any> = listSaver(
            save = { listOf(it.selected.name, it.detailOpen) },
            restore = { SettingsHostState(SettingsCategory.valueOf(it[0] as String), it[1] as Boolean) },
        )
    }
}
