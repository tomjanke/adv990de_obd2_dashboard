package de.adv990de.obd2.bluetooth

import android.bluetooth.BluetoothDevice

/**
 * Art der Verbindung. Ein gespeichertes Geraet mit dem frueheren Typ "BLE" wird als unbekannt gelesen (s. `AppPreferences.lastDevice`).
 * `DEMO` ist die Vorfuehr-Verbindung (es gibt sie in jedem Build, anders als `SIMULATOR`): sie nutzt dieselbe simulierte ECU, wird aber nie
 * gespeichert, nie aufgezeichnet und loest nie eine Wiederverbindung aus.
 */
enum class BtType { CLASSIC, SIMULATOR, DEMO }

data class ScannedDevice(
    val device: BluetoothDevice?,
    val type: BtType,
    val name: String
) {
    val address: String get() = device?.address ?: if (type == BtType.DEMO) "DEMO" else "SIMULATOR"

    companion object {
        /** Die Demo-Verbindung: kein Bluetooth-Geraet, Art [BtType.DEMO]. */
        fun demo(name: String): ScannedDevice = ScannedDevice(device = null, type = BtType.DEMO, name = name)
    }
}
