package de.adv990de.obd2.ui.dashboard

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/**
 * Die GPS-Geschwindigkeit des Dashboards **ohne Adapter** in km/h (Phase [DashboardPhase.Offline], Spezifikation 2026-12-20): die Geschwindigkeits-Kachel zeigt sie, solange kein
 * Adapter verbunden ist. `null`: GPS-Schalter aus, eine Verbindung steht (ein echter Adapter oder die Demo — dort kommt die Geschwindigkeit aus der Sitzung bzw. gar nicht), keine
 * Berechtigung oder kein Fix mit Geschwindigkeit ([speedKmh] ist die `GpsSpeedSource`).
 *
 * **Nur die Anzeige:** der Fluss ist von der Sitzung getrennt — er geht in keinen Tank- und Kilometerzaehler, in keine Aufzeichnung und in keinen Alarm. Er laeuft auch **nur, solange
 * die Oberflaeche sammelt** (`WhileSubscribed`, wie die Gelaende-Kachel): 5 s nachdem das Dashboard nicht mehr zu sehen ist, meldet sich der GPS-Empfaenger ab, und
 * `replayExpirationMillis = 0` vergisst den Wert (wer zurueckkommt, sieht keine alte Geschwindigkeit). Anders als [gpsSpeedFlow] (Eagerly, gehoert der Sitzung) ist das hier
 * zulaessig und noetig: ohne Sammler soll gar nichts laufen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun offlineGpsSpeedFlow(
    scope: CoroutineScope,
    useGpsSpeed: Flow<Boolean>,
    isConnected: Flow<Boolean>,
    speedKmh: Flow<Float?>,
): StateFlow<Float?> = combine(useGpsSpeed, isConnected) { gps, connected -> gps && !connected }
    .distinctUntilChanged()
    .flatMapLatest { active -> if (active) speedKmh else flowOf(null) }
    .stateIn(scope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), null)

/** Ein GPS-Empfaenger, der nie etwas meldet: der Standardwert des `DashboardViewModel` fuer Tests, die das GPS ohne Adapter nicht meinen (Hilt bindet die echte `GpsSpeedSource`). */
internal object SilentLocationSpeedProvider : de.adv990de.obd2.location.LocationSpeedProvider {
    override fun hasPermission(): Boolean = true
    override fun startUpdates(onSpeed: (Float?) -> Unit): (() -> Unit)? = {}
}
