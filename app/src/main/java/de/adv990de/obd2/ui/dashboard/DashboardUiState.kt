package de.adv990de.obd2.ui.dashboard

import de.adv990de.obd2.obd.model.SensorValue
import de.adv990de.obd2.ui.UiText

data class DashboardUiState(
    val readings: List<SensorValue> = emptyList(),
    val isConnected: Boolean = false,
    val isReconnecting: Boolean = false,
    val reconnectAttempt: Int = 0,
    // References RECONNECT_ATTEMPT_COUNT so the default stays in sync if it ever changes.
    val reconnectTotal: Int = RECONNECT_ATTEMPT_COUNT,
    // UiText: static messages use StringResource (localizable), dynamic messages (e.g. exception
    // messages from the BT stack) use DynamicString.
    val error: UiText? = null,
    val sparklines: Map<String, List<Float>> = emptyMap(),
    val rpmValue: Float = 0f,
    val engineTempC: Float? = null,
    val speedKmh: Float? = null,
    val gear: Int? = null,
    /** Steht und Motor laeuft (s. [isNeutral]) — schliesst [gear] aus: gesetzt ist hoechstens eines. */
    val isNeutral: Boolean = false,
    val oilBarColor: OilBarColor? = null,
    /**
     * Die Restzeit bis der Oel-Balken gruen wird ([oilBarGreenInMillis] in `OilTemperatureBar.kt`); die volle Dauer ([OIL_BAR_GREEN_HOLD_MS]), solange der Timer nicht laeuft.
     * Der Streifen zeigt daraus den Timer als fortlaufenden Farbwechsel von Gelb nach Gruen ([oilBarGreenShare], Nutzerwunsch 2026-10-16).
     */
    val oilBarGreenInMillis: Long = OIL_BAR_GREEN_HOLD_MS,
    /**
     * Die Verbindung steht, aber das Steuergeraet liefert seit [OBD_STALE_AFTER_MS] keine Messwerte
     * mehr (z. B. Zuendung aus): Kacheln und Drehzahlbalken zeigen dann "--" statt alter Zahlen
     * ([SessionEvent.Stale]). Mit der Verbindung ist [isConnected] false und dieses Feld auch.
     */
    val isStale: Boolean = false,
    /**
     * Der Link zum Adapter steht ([isConnected]), aber es kam noch kein Messwert: die Sitzung liest FIN und
     * Fehlercodes und wartet auf den ersten Zyklus. Bis 1.24.3 galt der Link erst mit dem ersten Wert als
     * "verbunden" — das Dashboard zeigte 2-10 s lang "Vorschau · nicht verbunden" (B24).
     */
    val awaitingFirstValues: Boolean = false,
    /**
     * Die ueber 10 s geglaettete Spannung und ihr Zustand ("laedt", "laedt kaum", "entlaedt") fuer den Balken der Spannungs-Kachel ([VoltageTrendTracker]); null ohne laufenden
     * Motor, in den ersten 15 s danach, bei zu wenigen Proben und ohne Verbindung. Wie Gang und Sparklines gehoert er zu EINER Verbindung.
     */
    val voltageTrend: VoltageTrend? = null,
    /**
     * Warum die Fahrzeugwerte fehlen, solange die Verbindung steht ([ValuesLostCause]): gesetzt genau dann, wenn [isStale] gilt. [ValuesLostCause.FROZEN] schon ab dem Beginn der Sperre
     * ([SessionEvent.Frozen]), nicht erst nach [OBD_STALE_AFTER_MS]. Bestimmt das laute Band ([valuesBanner]).
     */
    val valuesLost: ValuesLostCause? = null,
    /**
     * Die GPS-Geschwindigkeit, solange die Fahrzeugwerte fehlen (nur dann, [isStale]): sie haengt nicht am Adapter, die Geschwindigkeits-Kachel zeigt sie in diesem Zustand
     * ([withStaleGpsSpeed]). `null` ohne Fix, mit abgeschaltetem GPS und ausserhalb von "veraltet" (dort steht die Geschwindigkeit in [speedKmh]).
     */
    val gpsSpeedKmh: Float? = null,
    /** Warum gerade neu verbunden wird ([isReconnecting]); `null` ausserhalb eines Neuverbindens und bei einem Auto-Connect beim Start. Bestimmt mit [valuesLost] das laute Band. */
    val reconnectCause: ConnectionLostCause? = null,
    /**
     * Die Verbindung ist die Demo (`ObdRepository.isDemo`, gesetzt beim Aufbau des Links): die Sitzung schreibt nichts, loest keine Alarme aus und zaehlt keine Strecke.
     * Endet mit Leerlauf, Verlust und Fehler (der Zustand danach ist nie eine Demo).
     */
    val isDemo: Boolean = false,
) {
    companion object {
        fun disconnected(error: UiText? = null) = DashboardUiState(isConnected = false, error = error)
    }
}
