package de.adv990de.obd2.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import de.adv990de.obd2.logbook.DueState
import de.adv990de.obd2.logbook.GpsOdometer
import de.adv990de.obd2.logbook.LogType
import de.adv990de.obd2.logbook.MAINTENANCE_TYPES
import de.adv990de.obd2.logbook.MAX_ODOMETER_KM
import de.adv990de.obd2.logbook.MaintenanceIntervalLimits
import de.adv990de.obd2.logbook.decodeReminderMarks
import de.adv990de.obd2.logbook.encodeReminderMarks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Die Wartungsintervalle des Logbuchs (je Art in km und in Monaten, vom Nutzer festgelegt — **ohne Vorgabe**) und der GPS-Zaehler fuer den geschaetzten Kilometerstand ([GpsOdometer]) im DataStore.
 * Herausgeloest aus [AppPreferences] (wie [AlarmPreferences]); `AppPreferences` reicht Fluesse und Setter unveraendert nach aussen durch, [data] ist ihr Lese-Fluss.
 *
 * Die Schluessel sind persistierter Zustand — nie umbenennen oder mit anderer Bedeutung wiederverwenden (`MaintenancePreferencesTest` haelt sie fest). Ein gespeicherter Wert ausserhalb der
 * Grenzen (nur von Hand moeglich) liest als nicht festgelegt.
 */
internal class MaintenancePreferences(
    private val dataStore: DataStore<Preferences>,
    data: Flow<Preferences>,
    /** Der Lese-Fluss OHNE die Umwandlung von E/A-Fehlern in Standardwerte — nur fuer den Zaehler ([gpsOdometer]). */
    strictData: Flow<Preferences> = dataStore.data,
) {
    /** Die festgelegten Intervalle; eine Art ohne gueltigen Wert fehlt in der Karte. */
    val intervals: Flow<Map<LogType, Int>> = data.map { prefs ->
        buildMap {
            for (type in MAINTENANCE_TYPES) {
                val km = prefs[intervalKey(type)] ?: continue
                if (km in MaintenanceIntervalLimits.MIN_KM..MaintenanceIntervalLimits.MAX_KM) put(type, km)
            }
        }
    }.distinctUntilChanged()

    /** [km] = 0 loescht das Intervall der Art; sonst muss der Wert in [MaintenanceIntervalLimits] liegen (die Eingabe prueft das schon, das ist das Netz). */
    suspend fun setInterval(type: LogType, km: Int) {
        require(type in MAINTENANCE_TYPES) { "no maintenance interval for $type" }
        require(km == 0 || km in MaintenanceIntervalLimits.MIN_KM..MaintenanceIntervalLimits.MAX_KM) { "maintenance interval out of bounds: $km" }
        dataStore.edit { prefs -> if (km == 0) prefs.remove(intervalKey(type)) else prefs[intervalKey(type)] = km }
    }

    /** Die festgelegten Zeitintervalle in Monaten (unabhaengig vom Kilometerintervall derselben Art); eine Art ohne gueltigen Wert fehlt in der Karte. */
    val timeIntervals: Flow<Map<LogType, Int>> = data.map { prefs ->
        buildMap {
            for (type in MAINTENANCE_TYPES) {
                val months = prefs[timeKey(type)] ?: continue
                if (months in MaintenanceIntervalLimits.MIN_MONTHS..MaintenanceIntervalLimits.MAX_MONTHS) put(type, months)
            }
        }
    }.distinctUntilChanged()

    /** [months] = 0 loescht das Zeitintervall der Art; sonst muss der Wert in [MaintenanceIntervalLimits] liegen (die Eingabe prueft das schon, das ist das Netz). */
    suspend fun setTimeInterval(type: LogType, months: Int) {
        require(type in MAINTENANCE_TYPES) { "no maintenance interval for $type" }
        require(months == 0 || months in MaintenanceIntervalLimits.MIN_MONTHS..MaintenanceIntervalLimits.MAX_MONTHS) { "maintenance time interval out of bounds: $months" }
        dataStore.edit { prefs -> if (months == 0) prefs.remove(timeKey(type)) else prefs[timeKey(type)] = months }
    }

    /** Der Schalter der Wartungserinnerung (eine Systembenachrichtigung, **Standard aus**: der Nutzer schaltet sie ein). */
    val remindersEnabled: Flow<Boolean> = data.map { it[KEY_REMINDERS_ENABLED] ?: false }.distinctUntilChanged()

    suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_REMINDERS_ENABLED] = enabled }
    }

    /** Die zuletzt gemeldete Stufe je Wartungsart (**Zustand** der Erinnerung, nicht exportiert); ein fehlerhafter Eintrag im Text wird uebergangen ([decodeReminderMarks]). */
    val reminderMarks: Flow<Map<LogType, DueState>> = data.map { decodeReminderMarks(it[KEY_REMINDER_MARKS]) }.distinctUntilChanged()

    /** Schreibt die Marken als Text; leere Marken entfernen den Schluessel. */
    suspend fun setReminderMarks(marks: Map<LogType, DueState>) {
        val text = encodeReminderMarks(marks)
        dataStore.edit { if (text.isEmpty()) it.remove(KEY_REMINDER_MARKS) else it[KEY_REMINDER_MARKS] = text }
    }

    /**
     * Der GPS-Zaehler; `null`, solange keiner gespeichert ist. Ein negativer oder nicht endlicher Wert liest als 0.
     *
     * **Wirft bei einem E/A-Fehler** (eine [java.io.IOException] im Fluss) statt `null` ("nichts gespeichert") zu melden — wie [FuelPreferences.kmSinceFill]: `null` hiesse fuer den Leser
     * ([de.adv990de.obd2.data.LogbookOdometer]) "es gab nie einen Zaehler", und das naechste Schreiben ueberschriebe den echten.
     */
    val gpsOdometer: Flow<GpsOdometer?> = strictData.map { prefs ->
        val anchor = prefs[KEY_GPS_ANCHOR_KM] ?: return@map null
        GpsOdometer(anchor, (prefs[KEY_GPS_KM] ?: 0f).takeIf { it.isFinite() && it >= 0f } ?: 0f)
    }.distinctUntilChanged()

    suspend fun setGpsOdometer(anchorKm: Int, gpsKm: Float) {
        require(anchorKm in 0..MAX_ODOMETER_KM) { "odometer anchor out of bounds: $anchorKm" }
        require(gpsKm.isFinite() && gpsKm >= 0f) { "gps counter must be finite and >= 0: $gpsKm" }
        dataStore.edit {
            it[KEY_GPS_ANCHOR_KM] = anchorKm
            it[KEY_GPS_KM] = gpsKm
        }
    }

    private companion object {
        fun intervalKey(type: LogType) = intPreferencesKey("maintenance_interval_${type.name.lowercase()}_km")

        fun timeKey(type: LogType) = intPreferencesKey("maintenance_interval_${type.name.lowercase()}_months")

        val KEY_REMINDERS_ENABLED = booleanPreferencesKey("maintenance_reminders_enabled")
        val KEY_REMINDER_MARKS = stringPreferencesKey("maintenance_reminder_marks")
        val KEY_GPS_ANCHOR_KM = intPreferencesKey("logbook_gps_anchor_km")
        val KEY_GPS_KM = floatPreferencesKey("logbook_gps_km")
    }
}
