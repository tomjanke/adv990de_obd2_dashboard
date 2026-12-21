package de.adv990de.obd2.ui.navigation

import de.adv990de.obd2.logbook.LogType
import de.adv990de.obd2.transfer.DataPart
import de.adv990de.obd2.ui.transfer.TransferMode

sealed class Screen(val route: String) {
    object Dashboard : Screen("dashboard")
    object FreezeFrame : Screen("freeze_frame")
    /** Der Reiter "Fahrzeug": Fehlercodes (aktuell und Historie), Logbuch und Fahrzeug-Info unter einem Umschalter. */
    object Vehicle : Screen("vehicle")
    /** Der Reiter "Fahrten" (seit 1.33.0): die Fahrtenliste und die Tracks (Aufzeichnen, Umbenennen, Loeschen) als zwei Bereiche unter einem Umschalter. */
    object TripsAndFaults : Screen("trips_faults")
    object Settings : Screen("settings")
    object AppInfo : Screen("app_info")
    object AppLogs : Screen("app_logs")
    object CrashReports : Screen("crash_reports")
    object GearSettings : Screen("gear_settings")
    object Licenses : Screen("licenses")

    /**
     * Der Willkommensbildschirm (drei Wege und "Ueberspringen"). Beim ersten Start nach einer Neuinstallation steht er **vor** dem Navigationsgraphen (`AppNavHost`, kein Dashboard-Bild
     * zuvor); als Route ist er ueber Einstellungen → Info & Wartung → "Einfuehrung" erreichbar. Die Leiste ist dort ausgeblendet.
     */
    object Welcome : Screen("welcome")

    /** Die Koppelhilfe: fuenf Schritte, einen OBD2-Adapter zu koppeln und in der App zu waehlen (Einstellungen → Verbindung, Geraeteliste ohne gekoppelte Geraete). */
    object PairingHelp : Screen("pairing_help")

    /** Die Unterseite der Einstellungen (Gruppe "Fahrzeug") fuer die Wartungsintervalle des Logbuchs (Phase 3). */
    object MaintenanceIntervals : Screen("maintenance_intervals")

    /**
     * Die Eintragsseite des Logbuchs (neu oder bearbeiten), erreicht aus dem Bereich "Logbuch" des Reiters "Fahrten". Die Id des Eintrags ist ein optionales Argument:
     * `0` oder fehlend heisst neuer Eintrag. Die Route ist das **Muster** (`destination.route` liefert es), geoeffnet wird mit [routeFor].
     */
    object LogEntry : Screen("logbook_entry?id={id}") {
        fun routeFor(id: Long) = "logbook_entry?id=$id"
    }

    /**
     * Die Detailseite der Auswertung einer Art (Tanken, Oel oder Kuehlfluessigkeit), erreicht ueber eine Karte des Logbuchs. Die Art steht in der Route: [routeFor] setzt den Namen
     * des [LogType] ein, `route` ist das Muster (`destination.route`).
     */
    object LogbookStats : Screen("logbook_stats/{type}") {
        fun routeFor(type: LogType) = "logbook_stats/${type.name}"
    }

    /** Die Ansicht eines Tracks. Die Id steht in der Route: [routeFor] setzt sie ein, `route` ist das Muster (`destination.route`). */
    object TrackDetail : Screen("track_detail/{id}") {
        fun routeFor(id: Long) = "track_detail/$id"
    }

    /** Das Nachfahren eines Tracks (Position gegen die Linie, ohne Routenfuehrung). Die Id steht in der Route wie bei [TrackDetail]. */
    object TrackFollow : Screen("track_follow/{id}") {
        fun routeFor(id: Long) = "track_follow/$id"
    }

    /**
     * Die Seite „Daten sichern und wiederherstellen“ (Einstellungen → Info & Wartung) und ihre Abkuerzungen aus den Symbolen der Listen. Die Argumente sind alle optional:
     * `mode` (`export`/`import`), `part` (der Name einer [DataPart]-Art, leer = keine) und `pick` (der Dateidialog des Imports oeffnet sofort). Die Route ist das **Muster**
     * (`destination.route`), geoeffnet wird mit [routeFor].
     */
    object DataTransfer : Screen("data_transfer?mode={mode}&part={part}&pick={pick}") {
        fun routeFor(mode: TransferMode = TransferMode.EXPORT, part: DataPart? = null, pick: Boolean = false): String =
            "data_transfer?mode=${mode.name.lowercase()}&part=${part?.name.orEmpty()}&pick=$pick"
    }
}
