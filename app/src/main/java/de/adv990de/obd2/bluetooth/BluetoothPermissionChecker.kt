package de.adv990de.obd2.bluetooth

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import de.adv990de.obd2.ui.permission.allRequiredGranted
import de.adv990de.obd2.ui.permission.isPermissionGranted
import javax.inject.Inject

/**
 * Die Naht, an der Auto-Connect und Wiederverbindung fragen, ob sie ueberhaupt verbinden duerfen. Ohne die Bluetooth-Berechtigung tun beide nichts (kein Fehler, kein Dialog):
 * die App laeuft ohne sie, sie wird dort gefragt, wo der Nutzer verbindet (Einstellungen → Verbindung). Eine Schnittstelle, damit Tests sie ersetzen koennen (Hilt-gebunden in `BluetoothPermissionModule`).
 */
fun interface BluetoothPermissionChecker {
    fun hasBluetoothPermission(): Boolean
}

/** Liest den Stand bei jedem Aufruf neu (eine Berechtigung kann sich ausserhalb der App aendern); dieselbe Definition wie der Zustand der Oberflaeche ([allRequiredGranted]). */
class AndroidBluetoothPermissionChecker @Inject constructor(
    @ApplicationContext private val context: Context,
) : BluetoothPermissionChecker {
    override fun hasBluetoothPermission(): Boolean = allRequiredGranted(isGranted = context::isPermissionGranted)
}

/**
 * Darf der Koordinator zu [savedDevice] verbinden? Nein ohne Geraet, und nein ohne Bluetooth-Berechtigung, wenn das Geraet ein echter Adapter ([BtType.CLASSIC]) ist.
 * Der Simulator (nur Debug) und die Demo beruehren keine Bluetooth-Schnittstelle und brauchen sie nicht.
 */
fun shouldAutoConnect(hasBluetoothPermission: Boolean, savedDevice: ScannedDevice?): Boolean =
    savedDevice != null && (hasBluetoothPermission || savedDevice.type != BtType.CLASSIC)
