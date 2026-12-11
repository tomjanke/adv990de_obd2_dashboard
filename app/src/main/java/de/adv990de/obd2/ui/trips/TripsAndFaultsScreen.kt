package de.adv990de.obd2.ui.trips

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.components.SectionSwitch
import de.adv990de.obd2.ui.history.HistoryScreen
import de.adv990de.obd2.ui.tracks.TracksScreen

/**
 * Die zwei Bereiche des Reiters "Fahrten": die Fahrtenliste (aufgezeichnete OBD-Fahrten) und die Tracks (GPS-Aufzeichnungen zum Nachfahren). Fehlercodes,
 * Logbuch und Fahrzeug-Info stehen seit dem Umbau der Navigation im Reiter "Fahrzeug" ([de.adv990de.obd2.ui.vehicle.VehicleScreen]).
 */
internal enum class TripsSection(@StringRes val labelRes: Int) {
    Trips(R.string.trips_section_trips),
    Tracks(R.string.trips_section_tracks),
}

/** Test tag of one segment of the switch (`trips_section_Trips`, `trips_section_Tracks`). */
internal fun tripsSectionTestTag(section: TripsSection) = "trips_section_${section.name}"

/**
 * Der Reiter "Fahrten": Fahrtenliste und Tracks unter EINEM Umschalter. Beide Seiten behalten ihr Scaffold, ihre Top-Bar (Titel je Bereich) und ihre
 * Snackbar; der Umschalter kommt als Slot in ihren Inhalt (im Querformat, das der Nutzer ueberwiegend nutzt, ist die Hoehe knapp).
 *
 * Der Bereich ist gespeichert (`rememberSaveable`): eine Drehung und die Rueckkehr aus einem Track zeigen denselben Bereich. [initialSection] ist nur der Startwert.
 */
@Composable
internal fun TripsAndFaultsScreen(navController: NavController, initialSection: TripsSection = TripsSection.Trips) {
    var section by rememberSaveable { mutableStateOf(initialSection) }
    val switch: @Composable () -> Unit = {
        SectionSwitch(
            options = TripsSection.entries,
            selected = section,
            label = { stringResource(it.labelRes) },
            testTag = ::tripsSectionTestTag,
            onSelect = { section = it },
        )
    }

    when (section) {
        TripsSection.Trips -> HistoryScreen(navController = navController, header = switch)
        TripsSection.Tracks -> TracksScreen(navController = navController, header = switch)
    }
}
