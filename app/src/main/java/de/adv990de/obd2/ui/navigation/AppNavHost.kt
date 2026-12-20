package de.adv990de.obd2.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.components.BottomNav
import de.adv990de.obd2.ui.dashboard.DashboardScreen
import de.adv990de.obd2.ui.freezeframe.FreezeFrameScreen
import de.adv990de.obd2.ui.trips.TripsAndFaultsScreen
import de.adv990de.obd2.ui.settings.AppLogsScreen
import de.adv990de.obd2.ui.settings.CrashLogsScreen
import de.adv990de.obd2.ui.settings.CrashLogsViewModel
import de.adv990de.obd2.ui.settings.GearSettingsScreen
import de.adv990de.obd2.ui.settings.MaintenanceIntervalsScreen
import de.adv990de.obd2.ui.transfer.DataTransferScreen
import de.adv990de.obd2.ui.transfer.TRANSFER_MODE_ARG
import de.adv990de.obd2.ui.transfer.TRANSFER_PART_ARG
import de.adv990de.obd2.ui.transfer.TRANSFER_PICK_ARG
import de.adv990de.obd2.ui.settings.SettingsScreen
import de.adv990de.obd2.ui.appinfo.AppInfoScreen
import de.adv990de.obd2.ui.licenses.LicensesScreen
import de.adv990de.obd2.ui.pairing.PairingHelpScreen
import de.adv990de.obd2.ui.logbook.LOG_ENTRY_ID_ARG
import de.adv990de.obd2.ui.logbook.LOG_STATS_TYPE_ARG
import de.adv990de.obd2.ui.logbook.LogEntryScreen
import de.adv990de.obd2.ui.tracks.TRACK_ID_ARG
import de.adv990de.obd2.ui.tracks.TrackDetailScreen
import de.adv990de.obd2.ui.tracks.TrackFollowScreen
import de.adv990de.obd2.ui.logbook.LogbookStatsScreen
import de.adv990de.obd2.ui.vehicle.VehicleScreen

@Composable
fun AppNavHost(navController: NavHostController) {
    // Single Scaffold + BottomNav shared across all screens.
    // contentWindowInsets = WindowInsets(0) prevents the outer Scaffold from adding
    // system insets to innerPadding; each screen's own Scaffold handles those via
    // its default contentWindowInsets. Only the BottomNav height (which includes the
    // system bottom inset via NavigationBarDefaults.windowInsets) is applied here.
    // Der Hinweis nach einem Absturz: einmal je Prozess, eine Snackbar ohne Unterbrechung (kein Dialog am Lenker); die Aktion oeffnet die Seite der Berichte.
    val crashVm: CrashLogsViewModel = hiltViewModel()
    val unseenCrashReports by crashVm.unseenCount.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val noticeMessage = stringResource(R.string.crash_logs_notice)
    val noticeAction = stringResource(R.string.crash_logs_notice_action)
    LaunchedEffect(unseenCrashReports) {
        if (unseenCrashReports > 0 && crashVm.consumeNotice()) {
            val result = snackbarHostState.showSnackbar(noticeMessage, noticeAction, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) navController.openSubPage(Screen.CrashReports.route)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { BottomNav(navController) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
            // 220 ms Schieben fuer Unterseiten, 150 ms Ueberblenden zwischen Reitern (NavTransitions.kt).
            enterTransition = appEnterTransition,
            exitTransition = appExitTransition,
            popEnterTransition = appPopEnterTransition,
            popExitTransition = appPopExitTransition,
        ) {
            composable(Screen.Dashboard.route) { DashboardScreen(navController) }
            composable(Screen.FreezeFrame.route) { FreezeFrameScreen(navController) }
            composable(Screen.Vehicle.route) { VehicleScreen(navController) }
            composable(Screen.TripsAndFaults.route) { TripsAndFaultsScreen(navController) }
            composable(Screen.Settings.route) { SettingsScreen(navController) }
            composable(Screen.AppLogs.route) { AppLogsScreen(navController) }
            composable(Screen.CrashReports.route) { CrashLogsScreen(navController) }
            composable(Screen.GearSettings.route) { GearSettingsScreen(navController) }
            composable(Screen.AppInfo.route) { AppInfoScreen(navController) }
            composable(Screen.Licenses.route) { LicensesScreen(navController) }
            composable(Screen.MaintenanceIntervals.route) { MaintenanceIntervalsScreen(navController) }
            composable(Screen.PairingHelp.route) { PairingHelpScreen(navController) }
            // Die Eintragsseite des Logbuchs; die Id ist optional (0 = neuer Eintrag).
            composable(
                Screen.LogEntry.route,
                arguments = listOf(navArgument(LOG_ENTRY_ID_ARG) { type = NavType.LongType; defaultValue = 0L }),
            ) { LogEntryScreen(navController) }
            // „Daten sichern und wiederherstellen“; alle Argumente sind optional (Abkuerzungen aus den Listen setzen sie).
            composable(
                Screen.DataTransfer.route,
                arguments = listOf(
                    navArgument(TRANSFER_MODE_ARG) { type = NavType.StringType; defaultValue = "export" },
                    navArgument(TRANSFER_PART_ARG) { type = NavType.StringType; defaultValue = "" },
                    navArgument(TRANSFER_PICK_ARG) { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry -> DataTransferScreen(navController, pick = entry.arguments?.getBoolean(TRANSFER_PICK_ARG) ?: false) }
            // Tracks: die Liste und die Ansicht eines Tracks (die Id steht in der Route).
            composable(
                Screen.TrackDetail.route,
                arguments = listOf(navArgument(TRACK_ID_ARG) { type = NavType.LongType }),
            ) { TrackDetailScreen(navController) }
            composable(
                Screen.TrackFollow.route,
                arguments = listOf(navArgument(TRACK_ID_ARG) { type = NavType.LongType }),
            ) { TrackFollowScreen(navController) }
            // Die Detailseite der Auswertung; die Art (FUEL, OIL oder COOLANT) steht in der Route.
            composable(
                Screen.LogbookStats.route,
                arguments = listOf(navArgument(LOG_STATS_TYPE_ARG) { type = NavType.StringType }),
            ) { LogbookStatsScreen(navController) }
        }
    }
}
