package de.adv990de.obd2.ui.navigation

/**
 * The bottom-navigation tab that owns [route]: each tab owns its own route, and every sub-page
 * belongs to the tab it is opened from (freeze frame, logbook entry and logbook analysis → Fahrzeug;
 * the tracks pages → Fahrten; gear settings, app info, app logs, crash reports, licences, maintenance intervals, pairing help, welcome and
 * data transfer → Settings). `BottomNav` marks that tab as selected, so a
 * sub-page no longer leaves the whole bar without a highlight. Unknown or missing routes have no
 * parent. Pure, so the mapping is JVM-testable without a NavController.
 */
internal fun parentTab(route: String?): Screen? = when (route) {
    Screen.Dashboard.route -> Screen.Dashboard
    Screen.Vehicle.route,
    Screen.FreezeFrame.route,
    Screen.LogEntry.route,
    Screen.LogbookStats.route -> Screen.Vehicle
    Screen.TripsAndFaults.route,
    Screen.TrackDetail.route,
    Screen.TrackFollow.route -> Screen.TripsAndFaults
    Screen.Settings.route,
    Screen.AppInfo.route,
    Screen.AppLogs.route,
    Screen.CrashReports.route,
    Screen.GearSettings.route,
    Screen.Licenses.route,
    Screen.MaintenanceIntervals.route,
    Screen.PairingHelp.route,
    Screen.Welcome.route,
    Screen.DataTransfer.route -> Screen.Settings
    else -> null
}
