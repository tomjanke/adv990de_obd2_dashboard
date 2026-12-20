package de.adv990de.obd2.ui.vehicleinfo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.obd.ObdErrorMapper
import de.adv990de.obd2.obd.model.ObdException
import de.adv990de.obd2.report.ReportContextProvider
import de.adv990de.obd2.report.formatConnectionReport
import de.adv990de.obd2.ui.UiText
import de.adv990de.obd2.ui.demoStateIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Wo der Verbindungsbericht steht: noch keiner, wird gelesen, fertig (der Text) oder fehlgeschlagen (nie ein Teilbericht). */
sealed interface ReportState {
    data object Idle : ReportState
    data object Running : ReportState
    data class Ready(val text: String) : ReportState
    data class Failed(val message: UiText) : ReportState
}

/**
 * Der Zustand des Verbindungsberichts. Er liegt hier, nicht in der Oberflaeche: eine Drehung unterbricht den Lauf nicht und der fertige Text bleibt stehen.
 *
 * - **Ein Lauf zugleich:** [create] tut nichts, solange einer laeuft oder ohne Verbindung.
 * - **Kein Bericht aus alten Daten:** jeder Wechsel des Verbindungszustands (auch ein Wiederverbinden) setzt auf [ReportState.Idle] und entwertet einen laufenden Lauf —
 *   ein spaetes Ergebnis einer alten Verbindung schreibt nichts ([epoch], wie der Generationszaehler des `VehicleInfoViewModel`).
 * - **Eine verlorene Verbindung ist ein Fehler, kein Teilbericht:** sie setzt [ReportState.Failed] mit dem Text des `ObdErrorMapper` — auch, obwohl der Verlust selbst den
 *   Verbindungszustand gewechselt hat; der Fehler bleibt bis zum naechsten Verbinden stehen.
 */
@HiltViewModel
class ConnectionReportViewModel @Inject constructor(
    private val repo: ObdRepository,
    private val context: ReportContextProvider,
) : ViewModel() {

    private val _state = MutableStateFlow<ReportState>(ReportState.Idle)
    val state: StateFlow<ReportState> = _state.asStateFlow()

    /** Ohne Verbindung wird nichts gelesen; die Oberflaeche sagt dann "Nicht verbunden". */
    val isConnected: StateFlow<Boolean> = repo.isConnectedFlow

    /** In der Demo (simulierter Adapter) gibt es keinen Bericht: [create] liest nichts, die Oberflaeche sagt es und sperrt den Knopf. */
    val demo: StateFlow<Boolean> = repo.demoStateIn(viewModelScope)

    /** Zaehlt die Laeufe; nur der juengste darf schreiben ([create], [clear]). */
    private var run = 0

    /** Zaehlt die Wechsel des Verbindungszustands; ein Ergebnis, das ueber einen Wechsel hinweg eintrifft, gehoert zu einer alten Verbindung. */
    private var epoch = 0

    init {
        viewModelScope.launch {
            repo.isConnectedFlow.collect { connected ->
                epoch++
                // Ein Fehler (vor allem der Verlust selbst, dessen Meldung dem Wechsel zuvorkommen oder folgen kann) bleibt stehen, bis wieder verbunden wird.
                if (connected || _state.value !is ReportState.Failed) _state.value = ReportState.Idle
            }
        }
    }

    fun create() {
        if (repo.isDemo || !repo.isConnectedFlow.value || _state.value is ReportState.Running) return
        val mine = ++run
        val epochAtStart = epoch
        _state.value = ReportState.Running
        viewModelScope.launch {
            try {
                val facts = repo.connectionFacts()
                if (mine != run || epoch != epochAtStart) return@launch
                _state.value = if (facts == null) ReportState.Idle else ReportState.Ready(formatConnectionReport(context.header(), facts))
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                // Ein verlorener Link wechselt den Verbindungszustand selbst — sein Fehler soll trotzdem sichtbar werden; jeder andere Fehler einer alten Verbindung nicht.
                if (mine == run && (e is ObdException.ConnectionLost || epoch == epochAtStart)) {
                    _state.value = ReportState.Failed(ObdErrorMapper.toUiText(e))
                }
            }
        }
    }

    /** Verwirft den Text (oder den Fehler) und einen noch laufenden Lauf. */
    fun clear() {
        run++
        _state.value = ReportState.Idle
    }
}
