package de.adv990de.obd2.ui.settings

import androidx.annotation.StringRes
import de.adv990de.obd2.R
import de.adv990de.obd2.obd.WHITESPACE
import java.text.Normalizer
import java.util.Locale

/**
 * One searchable setting. [rowId] is the id of the row (`SettingsRow("…")`) the search jumps to; conditional child rows (alarm thresholds, roadbook
 * sensitivity) carry the id of the parent row that always exists, because the child row itself is missing from the list while its parent switch is off.
 * [requiresCrashReporting] marks the one entry that exists only in a build with crash reporting (the row is missing otherwise).
 */
internal class SettingsIndexEntry(
    val category: SettingsCategory,
    val rowId: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val summaryRes: Int? = null,
    val requiresCrashReporting: Boolean = false,
)

/** An index entry with its texts resolved in the device language (done by the caller, which has the resources). */
internal class ResolvedSettingsEntry(
    val entry: SettingsIndexEntry,
    val title: String,
    val summary: String,
    val categoryTitle: String,
)

/** Every setting with a title, in page order. [SettingsIndexSourceTest] keeps the list bound to the rows. */
internal val SETTINGS_INDEX: List<SettingsIndexEntry> = listOf(
    // Connection
    SettingsIndexEntry(SettingsCategory.Connection, "connection.demo", R.string.demo_device_name, R.string.demo_row_summary),
    SettingsIndexEntry(SettingsCategory.Connection, "connection.paired_devices_title", R.string.settings_paired_devices),
    SettingsIndexEntry(SettingsCategory.Connection, "connection.show_all_devices", R.string.settings_show_all_bt_devices, R.string.settings_show_all_bt_devices_desc),
    SettingsIndexEntry(SettingsCategory.Connection, "connection.pairing_help", R.string.pairing_title, R.string.pairing_row_summary),
    SettingsIndexEntry(SettingsCategory.Connection, "connection.watchdog_timeout", R.string.settings_obd_watchdog_timeout, R.string.settings_obd_watchdog_timeout_desc),
    SettingsIndexEntry(SettingsCategory.Connection, "connection.reconnect_base_delay", R.string.settings_reconnect_base_delay, R.string.settings_reconnect_base_delay_desc),
    // Dashboard & display
    SettingsIndexEntry(SettingsCategory.Display, "display.theme", R.string.settings_color_scheme),
    SettingsIndexEntry(SettingsCategory.Display, "display.imperial_units", R.string.settings_imperial_units, R.string.settings_imperial_units_desc),
    SettingsIndexEntry(SettingsCategory.Display, "display.dim_in_dark", R.string.settings_dim_in_dark, R.string.settings_dim_in_dark_desc),
    SettingsIndexEntry(SettingsCategory.Display, "display.track_maps", R.string.settings_track_maps, R.string.settings_track_maps_desc),
    SettingsIndexEntry(SettingsCategory.Display, "display.roadbook", R.string.settings_roadbook, R.string.settings_roadbook_desc),
    // The sensitivity row exists only while the roadbook is on: the entry points at the roadbook switch.
    SettingsIndexEntry(SettingsCategory.Display, "display.roadbook", R.string.settings_roadbook_sensitivity, R.string.settings_roadbook_sensitivity_desc),
    SettingsIndexEntry(SettingsCategory.Display, "display.hide_nav_on_drive", R.string.settings_hide_nav_on_drive, R.string.settings_hide_nav_on_drive_desc),
    SettingsIndexEntry(SettingsCategory.Display, "display.gps_speed", R.string.settings_gps_speed, R.string.settings_gps_speed_desc),
    SettingsIndexEntry(SettingsCategory.Display, "display.rpm_threshold", R.string.dashboard_rpm_threshold_label),
    SettingsIndexEntry(SettingsCategory.Display, "display.rpm_threshold", R.string.dashboard_rpm_dynamic_label, R.string.dashboard_rpm_dynamic_desc),
    SettingsIndexEntry(SettingsCategory.Display, "display.gear_ratios", R.string.settings_gear_ratios, R.string.settings_gear_ratios_summary),
    // Alarms (the threshold rows exist only while their alarm is on: the entries point at the alarm switch)
    SettingsIndexEntry(SettingsCategory.Alarms, "alarms.voltage_enabled", R.string.settings_alarm_voltage_title, R.string.settings_alarm_voltage_summary),
    SettingsIndexEntry(SettingsCategory.Alarms, "alarms.voltage_enabled", R.string.settings_alarm_voltage_notice, R.string.settings_alarm_voltage_notice_desc),
    SettingsIndexEntry(SettingsCategory.Alarms, "alarms.voltage_enabled", R.string.settings_alarm_voltage_warning, R.string.settings_alarm_voltage_warning_desc),
    SettingsIndexEntry(SettingsCategory.Alarms, "alarms.coolant_enabled", R.string.settings_alarm_coolant_title, R.string.settings_alarm_coolant_summary),
    SettingsIndexEntry(SettingsCategory.Alarms, "alarms.coolant_enabled", R.string.settings_alarm_coolant_notice, R.string.settings_alarm_coolant_notice_desc),
    SettingsIndexEntry(SettingsCategory.Alarms, "alarms.coolant_enabled", R.string.settings_alarm_coolant_warning, R.string.settings_alarm_coolant_warning_desc),
    SettingsIndexEntry(SettingsCategory.Alarms, "alarms.faults_enabled", R.string.settings_alarm_faults_title, R.string.settings_alarm_faults_summary),
    // Recording
    SettingsIndexEntry(SettingsCategory.Recording, "recording.log_only_dtc", R.string.settings_log_only_dtc, R.string.settings_log_only_dtc_desc),
    // Vehicle & fuel
    SettingsIndexEntry(SettingsCategory.Vehicle, "vehicle.fuel_range", R.string.settings_fuel_range_title, R.string.settings_fuel_range_help),
    SettingsIndexEntry(SettingsCategory.Vehicle, "vehicle.fuel_capacity", R.string.settings_fuel_capacity_title, R.string.settings_fuel_capacity_help),
    SettingsIndexEntry(SettingsCategory.Vehicle, "vehicle.fuel_reserve", R.string.settings_fuel_reserve_title, R.string.settings_fuel_reserve_help),
    SettingsIndexEntry(SettingsCategory.Vehicle, "vehicle.maintenance_intervals", R.string.settings_maintenance_title, R.string.settings_maintenance_summary),
    SettingsIndexEntry(SettingsCategory.Vehicle, "vehicle.maintenance_reminders", R.string.settings_maintenance_reminders_title, R.string.settings_maintenance_reminders_summary),
    // Info & maintenance
    SettingsIndexEntry(SettingsCategory.Info, "info.crash_reports", R.string.settings_crash_reports_title, R.string.settings_crash_reports_summary, requiresCrashReporting = true),
    SettingsIndexEntry(SettingsCategory.Info, "info.data_transfer", R.string.settings_data_transfer, R.string.settings_data_transfer_summary),
    SettingsIndexEntry(SettingsCategory.Info, "info.app_logs", R.string.settings_app_logs, R.string.settings_app_logs_summary),
    SettingsIndexEntry(SettingsCategory.Info, "info.crash_logs", R.string.settings_crash_logs, R.string.settings_crash_logs_summary),
    SettingsIndexEntry(SettingsCategory.Info, "info.app_info", R.string.settings_app_info, R.string.settings_app_info_summary),
    SettingsIndexEntry(SettingsCategory.Info, "info.onboarding", R.string.settings_onboarding_title, R.string.settings_onboarding_summary),
)

/** Longest query the search looks at; the rest is cut off (a pasted wall of text must not cost anything). */
internal const val MAX_SEARCH_QUERY_CHARS = 64

/**
 * Lower case ([Locale.ROOT]), accents removed (NFD without combining marks), `ß` as `ss`, whitespace collapsed and trimmed.
 * The same function normalises query and texts, so `vehiculo` finds „Vehículo“ and `strasse` finds „Straße“.
 */
internal fun normalizeForSearch(text: String): String {
    val folded = text.lowercase(Locale.ROOT).replace("ß", "ss")
    val decomposed = Normalizer.normalize(folded, Normalizer.Form.NFD)
    val withoutMarks = buildString(decomposed.length) {
        for (c in decomposed) if (Character.getType(c) != Character.NON_SPACING_MARK.toInt()) append(c)
    }
    return withoutMarks.trim().split(WHITESPACE).filter { it.isNotEmpty() }.joinToString(" ")
}

/**
 * The entries that contain **every** word of [query] (plain substring, no regex) in title, summary or category title.
 * Order: title starts with the first word, then title contains all words, then the rest; equal ranks keep the order of [entries].
 */
internal fun searchSettings(query: String, entries: List<ResolvedSettingsEntry>): List<ResolvedSettingsEntry> {
    val words = normalizeForSearch(query.take(MAX_SEARCH_QUERY_CHARS)).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    return entries.mapNotNull { e ->
        val title = normalizeForSearch(e.title)
        val haystack = "$title ${normalizeForSearch(e.summary)} ${normalizeForSearch(e.categoryTitle)}"
        if (!words.all { it in haystack }) return@mapNotNull null
        val rank = when {
            title.startsWith(words.first()) -> 0
            words.all { it in title } -> 1
            else -> 2
        }
        rank to e
    }.sortedBy { it.first }.map { it.second } // sortedBy is stable
}
