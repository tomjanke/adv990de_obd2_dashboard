package de.adv990de.obd2.ui.welcome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import de.adv990de.obd2.ui.navigation.Screen
import de.adv990de.obd2.ui.navigation.rememberClosePage
import de.adv990de.obd2.ui.navigation.switchTab
import de.adv990de.obd2.ui.settings.SettingsViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Wie lange der Weg "Demo ansehen" auf den Start der Demo wartet; die Demo ist lokal (kein Bluetooth) und steht in Millisekunden, die Frist faengt nur einen Fehler ab. */
internal const val DEMO_START_WAIT_MS = 5_000L

/**
 * Wartet, bis die Demo laeuft ([demoActive] wird wahr). `false` = nicht in [timeoutMs] gestartet (gesperrt oder Fehler): der Weg fuehrt trotzdem zum Dashboard, das dann zeigt, was
 * wirklich steht. Noetig, weil das ViewModel, das die Demo startet, mit der Seite endet: eine zu frueh verlassene Seite braeche den Start mitten im Aufbau ab.
 */
internal suspend fun awaitDemoStarted(demoActive: Flow<Boolean>, timeoutMs: Long = DEMO_START_WAIT_MS): Boolean =
    withTimeoutOrNull(timeoutMs) { demoActive.first { it } } != null

/**
 * Der Willkommensbildschirm mit seinen ViewModels. [onTarget] bekommt das Ziel des gewaehlten Weges, **nachdem** der Erledigt-Merker gesetzt ist (und, beim Weg "Demo ansehen", nachdem
 * die Demo laeuft); wie navigiert wird, entscheidet der Aufrufer (beim ersten Start vor dem Navigationsgraphen, sonst als Seite). [onBack] zeigt die Kopfleiste mit Pfeil (nur als Seite).
 * Das System-"Zurueck" ist nicht abgefangen: beim ersten Start verlaesst es die App wie am Dashboard, als Seite fuehrt es zurueck — beides setzt den Merker nicht.
 */
@Composable
fun WelcomeScreen(
    onTarget: (WelcomeTarget) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    vm: WelcomeViewModel = hiltViewModel(),
    settingsVm: SettingsViewModel = hiltViewModel(),
) {
    val settings by settingsVm.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    // Nicht gespeichert: eine Drehung bricht das Warten ab (der Scope stirbt), und ein gespeichertes "busy" liesse alle Wege fuer immer gesperrt.
    var busy by remember { mutableStateOf(false) }
    WelcomeContent(
        demoBlock = settings.demoBlock,
        busy = busy,
        onBack = onBack,
        modifier = modifier,
        onChoose = { choice ->
            if (busy) return@WelcomeContent
            if (choice == WelcomeChoice.Demo) {
                busy = true
                scope.launch {
                    // Laeuft die Demo schon (zweiter Besuch der Einfuehrung), wird sie nicht noch einmal gestartet.
                    if (!settings.demoActive) settingsVm.startDemo()
                    awaitDemoStarted(settingsVm.uiState.map { it.demoActive })
                    onTarget(vm.finish(choice))
                }
            } else {
                onTarget(vm.finish(choice))
            }
        },
    )
}

/** Der Willkommensbildschirm als Seite des Navigationsgraphen (Einstellungen → Info & Wartung → "Einfuehrung"): ein Weg verlaesst sie wie ein Reiterwechsel. */
@Composable
fun WelcomeRoute(navController: NavController) {
    val close = rememberClosePage(navController)
    WelcomeScreen(
        onTarget = { target -> navController.leaveWelcomePage(target, close) },
        onBack = close,
    )
}

/**
 * Wohin die Seite nach einem Weg fuehrt: die Koppelhilfe ersetzt sie (Zurueck fuehrt zu den Einstellungen), Dashboard und Fahrzeug sind ein Reiterwechsel (die Seite liegt oberhalb des
 * Reiters und wird dabei abgeraeumt), "Ueberspringen" schliesst sie.
 */
internal fun NavController.leaveWelcomePage(target: WelcomeTarget, close: () -> Unit) {
    when (target) {
        WelcomeTarget.PairingHelp -> navigate(Screen.PairingHelp.route) {
            popUpTo(Screen.Welcome.route) { inclusive = true }
            launchSingleTop = true
        }
        // Erst die Seite samt sich selbst abraeumen: der Reiterwechsel sichert alles oberhalb des Startziels als Zustand des verlassenen Reiters, und "Mehr" brachte die Willkommensseite
        // (samt ViewModels) mit zurueck.
        // Das Dashboard liegt schon unter der Seite: zurueckgehen statt "navigieren". Ein `switchTab(Dashboard)` unmittelbar nach dem Abraeumen der Seite blieb am Geraet wirkungslos (der
        // Stapel blieb [Dashboard, Einstellungen]; gemessen mit dem Test der Demo-Variante). Ist es nicht erreichbar, gilt der Reiterwechsel.
        WelcomeTarget.Dashboard -> {
            popBackStack(Screen.Welcome.route, inclusive = true)
            if (!popBackStack(Screen.Dashboard.route, inclusive = false)) switchTab(Screen.Dashboard)
        }
        WelcomeTarget.Logbook -> { popBackStack(Screen.Welcome.route, inclusive = true); switchTab(Screen.Vehicle) }
        WelcomeTarget.Stay -> close()
    }
}
