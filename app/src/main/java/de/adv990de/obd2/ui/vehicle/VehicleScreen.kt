package de.adv990de.obd2.ui.vehicle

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
import de.adv990de.obd2.ui.logbook.LogbookScreen
import de.adv990de.obd2.ui.vehicleinfo.VehicleInfoScreen

/**
 * Die vier Bereiche des Reiters "Fahrzeug": die zwei Ansichten der Fehlercodes — was das Fahrzeug jetzt meldet ("Aktuell") und was es frueher gemeldet
 * hat ("Historie") —, das Logbuch und die Fahrzeug-Info (FIN). "Aktuell" und "Historie" sind die Ansichten der DTC-Seite, ihre Texte bleiben.
 */
internal enum class VehicleSection(@StringRes val labelRes: Int) {
    Current(R.string.dtc_tab_current),
    History(R.string.dtc_tab_history),
    Logbook(R.string.trips_section_logbook),
    Info(R.string.vehicle_section_info),
    ;

    /** Zeigt die Fehlerhistorie (lokale Aufzeichnung) statt der Live-Liste. */
    val showsFaultHistory: Boolean get() = this == History
}

/** Test tag of one segment of the switch (`vehicle_section_Current`, …). */
internal fun vehicleSectionTestTag(section: VehicleSection) = "vehicle_section_${section.name}"

/**
 * Der Reiter "Fahrzeug": Fehlercodes, Logbuch und Fahrzeug-Info unter EINEM Umschalter. Die Seiten behalten ihr Scaffold, ihre Top-Bar (Titel je Bereich)
 * und ihre Snackbar; der Umschalter kommt als Slot in ihren Inhalt (im Querformat, das der Nutzer ueberwiegend nutzt, ist die Hoehe knapp).
 *
 * Der Bereich ist gespeichert (`rememberSaveable`): eine Drehung und die Rueckkehr aus dem Freeze-Frame zeigen denselben Bereich. Die ViewModels der
 * Seiten bleiben beim Wechsel, eine offene Loeschung (Rueckgaengig-Fenster) laeuft bis zu ihrem Ende weiter. Ohne Verbindung liest keiner der Bereiche
 * etwas vom Fahrzeug.
 *
 * [initialSection] ist nur der Startwert (das Logbuch; Tests, die direkt eine andere Ansicht brauchen).
 */
@Composable
internal fun VehicleScreen(navController: NavController, initialSection: VehicleSection = VehicleSection.Logbook) {
    var section by rememberSaveable { mutableStateOf(initialSection) }
    val switch: @Composable () -> Unit = {
        SectionSwitch(
            options = VehicleSection.entries,
            selected = section,
            label = { stringResource(it.labelRes) },
            testTag = ::vehicleSectionTestTag,
            onSelect = { section = it },
        )
    }

    // EIN Aufrufpunkt fuer die DTC-Seite: ein Wechsel zwischen "Aktuell" und "Historie" baut sie nicht neu auf (sie liest beim Betreten vom
    // Fahrzeug); zwei Zweige liessen den LaunchedEffect bei jedem Wechsel erneut laufen.
    when (section) {
        VehicleSection.Logbook -> LogbookScreen(navController = navController, header = switch)
        VehicleSection.Info -> VehicleInfoScreen(navController = navController, header = switch)
        else -> DtcScreen(navController = navController, showHistory = section.showsFaultHistory, header = switch)
    }
}
