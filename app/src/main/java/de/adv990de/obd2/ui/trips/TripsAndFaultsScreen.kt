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
import de.adv990de.obd2.ui.dtc.DtcScreen
import de.adv990de.obd2.ui.history.HistoryScreen
import de.adv990de.obd2.ui.logbook.LogbookScreen

/**
 * Die vier Bereiche unter dem Menuepunkt "Fahrten": die Fahrten, die zwei Ansichten der Fehlercodes — was das Fahrzeug jetzt meldet ("Aktuell") und was es frueher
 * gemeldet hat ("Historie") — und das Logbuch (seit 1.42.0). "Aktuell" und "Historie" sind die Ansichten der DTC-Seite, ihre Texte bleiben.
 */
internal enum class TripsSection(@StringRes val labelRes: Int) {
    Trips(R.string.trips_section_trips),
    Current(R.string.dtc_tab_current),
    History(R.string.dtc_tab_history),
    Logbook(R.string.trips_section_logbook),
    ;

    /** Zeigt die Fehlerhistorie (lokale Aufzeichnung) statt der Live-Liste. */
    val showsFaultHistory: Boolean get() = this == History

    /** Gehoert zur DTC-Seite (Fehlercodes): "Aktuell" und "Historie", nicht die Fahrten und nicht das Logbuch. */
    val isFaultCodes: Boolean get() = this == Current || this == History
}

/** Test tag of one segment of the switch (`trips_section_Trips`, …). */
internal fun tripsSectionTestTag(section: TripsSection) = "trips_section_${section.name}"

/**
 * Der Menuepunkt "Fahrten" (seit 1.33.0): die Fahrtenliste, die Fehlercodes (seit 1.42.0 auch das Logbuch) unter EINEM Umschalter statt mehrerer Reiter.
 * Die beiden Seiten behalten ihr Scaffold, ihre Top-Bar (Titel je Bereich: "Fahrtenverlauf" bzw. "Fehlercodes (DTCs)") und ihre Snackbar;
 * der Umschalter kommt als Slot in ihren Inhalt. Ein Umschalter statt zweier verschachtelter: im Querformat, das der Nutzer ueberwiegend
 * nutzt, ist die Hoehe knapp.
 *
 * Der Bereich ist gespeichert (`rememberSaveable`): eine Drehung und die Rueckkehr aus dem Freeze-Frame zeigen denselben Bereich. Beim
 * Wechsel zwischen den Bereichen gilt, was heute beim Wechsel zwischen Reitern gilt: die ViewModels der Seiten bleiben, eine offene Loeschung
 * (Rueckgaengig-Fenster) laeuft bis zu ihrem Ende weiter, auch wenn die Snackbar mit ihrem Scaffold verschwindet.
 *
 * [initialSection] ist nur der Startwert (Tests, die direkt eine Ansicht der DTC-Seite brauchen).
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

    // EIN Aufrufpunkt fuer die DTC-Seite: ein Wechsel zwischen "Aktuell" und "Historie" baut sie nicht neu auf (sie liest beim Betreten vom
    // Fahrzeug); zwei Zweige liessen den LaunchedEffect bei jedem Wechsel erneut laufen.
    when {
        section == TripsSection.Trips -> HistoryScreen(navController = navController, header = switch)
        section == TripsSection.Logbook -> LogbookScreen(navController = navController, header = switch)
        else -> DtcScreen(navController = navController, showHistory = section.showsFaultHistory, header = switch)
    }
}
