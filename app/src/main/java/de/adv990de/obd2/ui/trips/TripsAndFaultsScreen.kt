package de.adv990de.obd2.ui.trips

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import de.adv990de.obd2.ui.history.HistoryScreen

/**
 * Der Reiter "Fahrten" (seit 1.33.0): die Fahrtenliste. Fehlercodes, Logbuch und Fahrzeug-Info stehen seit dem Umbau der Navigation im Reiter
 * "Fahrzeug" ([de.adv990de.obd2.ui.vehicle.VehicleScreen]); die Tracks kommen als zweiter Bereich mit einem Umschalter wieder dazu. Vorlaeufig zeigt
 * der Reiter nur [HistoryScreen] ohne Umschalter; die Seite behaelt ihr Scaffold, ihre Top-Bar und ihre Snackbar.
 */
@Composable
internal fun TripsAndFaultsScreen(navController: NavController) {
    HistoryScreen(navController = navController)
}
