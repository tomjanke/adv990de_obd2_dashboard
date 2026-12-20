package de.adv990de.obd2.ui

import de.adv990de.obd2.data.ObdRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * [ObdRepository.isDemo] als Zustand fuer die Fahrzeug-Seiten (Fehlercodes, FIN, Freeze-Frame, Verbindungsbericht): die Demo liest nichts
 * vom "Fahrzeug". Der Startwert ist der aktuelle Stand, nicht `false` — eine Seite, die waehrend der Demo geoeffnet wird, zeigt keinen Frame lang
 * die Lese-Oberflaeche. Die Entscheidung "lesen oder nicht" faellt in den ViewModels an `isDemo` selbst, nie an diesem verzoegerten Abbild.
 */
internal fun ObdRepository.demoStateIn(scope: CoroutineScope): StateFlow<Boolean> =
    isDemoFlow.stateIn(scope, SharingStarted.Eagerly, isDemo)
