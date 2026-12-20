package de.adv990de.obd2.ui.dashboard

import androidx.annotation.StringRes
import de.adv990de.obd2.R
import de.adv990de.obd2.obd.DerivedPids
import de.adv990de.obd2.obd.PidRegistry

/**
 * Bestimmt, was eine Kachel anzeigt, solange kein Messwert vorliegt.
 *
 * Bis 1.9.1 stand dort immer der Hinweis auf die Belegung per Long-Press — auch dann, wenn der
 * Slot laengst belegt war und schlicht das Fahrzeug den PID nicht liefert. Gerade bei Motorraedern
 * ist das der Normalfall: Geschwindigkeit (010D) kommt dort oft vom ABS-Steuergeraet und liegt
 * gar nicht auf dem OBD2-Bus.
 *
 * @param pidId der dem Slot zugewiesene PID, leer wenn nicht belegt
 * @param supportedPidIds vom Steuergeraet gemeldete PID-Menge; null solange die Discovery laeuft
 * @param isConnected ohne Verbindung laesst sich ueber Unterstuetzung nichts sagen — die Kachel sagt stattdessen, was fehlt: ein Adapter
 * @param gpsSpeedEnabled ist der GPS-Schalter an, ist die Geschwindigkeit nicht "nicht
 *        unterstuetzt", sondern wartet auf einen Fix — eine Aussage ueber das Fahrzeug waere hier
 *        schlicht falsch
 * @param gpsPermissionMissing bei eingeschaltetem GPS fehlt die Standortberechtigung (entzogen, B10):
 *        "wartet auf ein GPS-Signal" wuerde ewig warten, deshalb sagt die Kachel, was fehlt
 */
@StringRes
fun slotPlaceholderRes(
    pidId: String?,
    supportedPidIds: Set<String>?,
    isConnected: Boolean,
    gpsSpeedEnabled: Boolean = false,
    gpsPermissionMissing: Boolean = false,
): Int = when {
    pidId.isNullOrBlank() -> R.string.dashboard_slot_empty
    // Die Gelaende-Kachel ist kein PID des Fahrzeugs: "nicht vom Fahrzeug" waere falsch, ihr fehlt nur GPS (Schalter, Berechtigung oder noch kein Fix).
    pidId == DerivedPids.TERRAIN_ID && !gpsSpeedEnabled -> R.string.dashboard_slot_terrain_gps_off
    pidId == DerivedPids.TERRAIN_ID && gpsPermissionMissing -> R.string.dashboard_slot_gps_permission
    pidId == DerivedPids.TERRAIN_ID -> R.string.dashboard_slot_waiting_gps
    gpsSpeedEnabled && pidId == PidRegistry.SPEED.id && gpsPermissionMissing -> R.string.dashboard_slot_gps_permission
    gpsSpeedEnabled && pidId == PidRegistry.SPEED.id -> R.string.dashboard_slot_waiting_gps
    // Ohne Adapter fehlt jeder OBD-Kachel dasselbe: der Adapter (die Geschwindigkeit mit GPS-Schalter ist oben schon abgehandelt, die Gelaende-Kachel braucht keinen).
    !isConnected -> R.string.dashboard_tile_needs_adapter
    supportedPidIds != null && pidId !in supportedPidIds ->
        R.string.dashboard_slot_unsupported
    else -> R.string.dashboard_slot_empty
}

/**
 * Welcher Hinweis in eine Kachel gedruckt wird, die nur "--" zeigt (Vorschau-Belegung ohne Fahrzeugwert): nur die **Gruende** — der Adapter fehlt, das GPS wartet auf einen Fix,
 * die Standortberechtigung fehlt. Die allgemeinen Hinweise ("Lang druecken, um einen Sensor zu belegen", "Vom Fahrzeug nicht unterstuetzt") bleiben dem leeren Slot vorbehalten
 * (`EmptySlot`): in einer belegten Kachel waeren sie Rauschen oder, bei einem Fahrzeug im Vorschau-Zustand, eine Aussage ohne Grundlage. `null` = kein Hinweis.
 */
@StringRes
internal fun tileHintRes(@StringRes placeholderRes: Int): Int? = when (placeholderRes) {
    R.string.dashboard_tile_needs_adapter, R.string.dashboard_slot_waiting_gps, R.string.dashboard_slot_gps_permission -> placeholderRes
    else -> null
}

/**
 * Der Hinweis, den eine "--"-Kachel in der aktuellen Lage tatsaechlich traegt: nur in [DashboardPhase.Offline] und [DashboardPhase.Stale] (dort fehlt der Fahrzeugwert und kommt nicht
 * gleich; in "warte auf Werte" kann die Geschwindigkeit des Fahrzeugs jeden Moment eintreffen, ein "Warte auf GPS-Signal" waere dort die falsche Auskunft) und "Mit Adapter verbinden" nicht,
 * solange die App selbst gerade neu verbindet ([isReconnecting]; das Band sagt dann "Verbindungsversuch n/5"). `null` = kein Hinweis.
 */
@StringRes
internal fun tileHintFor(@StringRes placeholderRes: Int, phase: DashboardPhase, isReconnecting: Boolean): Int? {
    if (phase != DashboardPhase.Offline && phase != DashboardPhase.Stale) return null
    if (placeholderRes == R.string.dashboard_tile_needs_adapter && isReconnecting) return null
    return tileHintRes(placeholderRes)
}
