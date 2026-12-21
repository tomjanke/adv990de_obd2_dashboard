package de.adv990de.obd2.ui.welcome

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import de.adv990de.obd2.di.ApplicationScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Die drei Wege des Willkommensbildschirms und "Ueberspringen". */
enum class WelcomeChoice { Adapter, Demo, LogbookOnly, Skip }

/** Wohin ein Weg fuehrt: die Koppelhilfe, das Dashboard (mit der Demo-Leiste, wenn die Demo laeuft) oder der Bereich Fahrzeug → Logbuch. "Ueberspringen" bleibt, wo die Seite war. */
enum class WelcomeTarget { PairingHelp, Dashboard, Logbook, Stay }

/** Die Zuordnung Weg → Ziel (rein). */
fun welcomeTargetFor(choice: WelcomeChoice): WelcomeTarget = when (choice) {
    WelcomeChoice.Adapter -> WelcomeTarget.PairingHelp
    WelcomeChoice.Demo -> WelcomeTarget.Dashboard
    WelcomeChoice.LogbookOnly -> WelcomeTarget.Logbook
    WelcomeChoice.Skip -> WelcomeTarget.Stay
}

/**
 * Haelt den Erledigt-Merker des Willkommensbildschirms. **Jeder Weg und "Ueberspringen" setzen ihn** ([finish]); die Demo selbst startet die Oberflaeche ueber das `SettingsViewModel`
 * (eine Stelle fuer die Startregel der Demo). Das Schreiben laeuft im `@ApplicationScope`: die Seite wird gleich nach der Wahl verlassen, ihr ViewModel stirbt dabei, und ein
 * im `viewModelScope` begonnenes Schreiben ginge verloren. Ein Fehler beim Schreiben (E/A) heisst nur, dass der Bildschirm beim naechsten Start noch einmal erscheint — er blockiert
 * nie den Weg.
 */
@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val appLog: AppLogRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    /** Merkt, dass die Einfuehrung erledigt ist, und liefert das Ziel des Weges. */
    fun finish(choice: WelcomeChoice): WelcomeTarget {
        markDone()
        return welcomeTargetFor(choice)
    }

    private fun markDone(): Job = applicationScope.launch {
        try {
            appPreferences.setOnboardingDone(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            appLog.log(LogLevel.WARN, "Welcome screen: could not store that it is done: ${e.message ?: e.javaClass.simpleName}")
        }
    }
}
