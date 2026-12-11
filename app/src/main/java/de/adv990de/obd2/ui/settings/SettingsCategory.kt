package de.adv990de.obd2.ui.settings

import androidx.annotation.StringRes
import de.adv990de.obd2.R

/**
 * Die sechs Kategorien der Einstellungsseite, in der Reihenfolge der Seite. Der Titel ist die Überschrift der Gruppe
 * (dieselben Texte wie bisher); [testTag] ist der Anker für Tests und die spätere Kategorieliste.
 */
internal enum class SettingsCategory(@param:StringRes val titleRes: Int, val testTag: String) {
    Connection(R.string.settings_connection_section, "settings_category_connection"),
    Display(R.string.settings_display_section, "settings_category_display"),
    Alarms(R.string.settings_alarms_section, "settings_category_alarms"),
    Recording(R.string.settings_recording_section, "settings_category_recording"),
    Vehicle(R.string.settings_group_vehicle, "settings_category_vehicle"),
    Info(R.string.settings_group_info, "settings_category_info"),
}
