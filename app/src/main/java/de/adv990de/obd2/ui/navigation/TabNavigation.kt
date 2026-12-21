package de.adv990de.obd2.ui.navigation

import androidx.navigation.NavController

/**
 * Wechselt zu einem Reiter der Hauptmenue-Leiste: den Zustand des verlassenen Reiters sichern, den des Ziels wiederherstellen, nie zwei Instanzen derselben Startseite uebereinander.
 * **Eine** Stelle fuer die Leiste ([de.adv990de.obd2.ui.components.BottomNav]) und die Wege des Willkommensbildschirms (Einfuehrung aus den Einstellungen → Dashboard oder Fahrzeug).
 */
internal fun NavController.switchTab(screen: Screen) {
    navigate(screen.route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
