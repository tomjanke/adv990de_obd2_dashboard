package de.adv990de.obd2.ui.settings

import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.ui.permission.BluetoothPermissionState
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Die Verbindungs-Kategorie ohne Bluetooth-Berechtigung: der Weg zur Berechtigung steht gleich unter der Demo (die Demo braucht sie nicht), und "Keine gekoppelten Geraete" wird nicht
 * behauptet, solange die Liste nur deshalb leer ist, weil sie nicht gelesen werden darf. Mit Berechtigung ist alles wie vorher.
 */
class ConnectionRowsPermissionTest {

    private fun ids(granted: Boolean, state: SettingsUiState = SettingsUiState()) = connectionRows(
        state, vm = mockk(), showAllBtDevices = false, watchdogTimeoutSeconds = 20, reconnectBaseDelaySeconds = 3,
        bluetoothPermission = BluetoothPermissionState { granted }, onGrantBluetooth = {}, onOpenAppSettings = {}, onConnect = {}, onOpenPairingHelp = {},
    ).map { it.id }

    @Test
    fun `without the permission the prompt row follows the demo row and the empty-list text is not claimed`() {
        val ids = ids(granted = false)

        assertEquals("connection.demo", ids.first())
        assertEquals("connection.bluetooth_permission_hint", ids[1])
        assertFalse("connection.no_devices" in ids)
    }

    @Test
    fun `with the permission there is no prompt row and an empty list says no paired devices`() {
        val ids = ids(granted = true)

        assertFalse("connection.bluetooth_permission_hint" in ids)
        assertTrue("connection.no_devices" in ids)
    }

    @Test
    fun `the pairing help is reachable from the category with and without the permission`() {
        assertTrue("connection.pairing_help" in ids(granted = false))
        assertTrue("connection.pairing_help" in ids(granted = true))
    }

    @Test
    fun `paired devices are listed regardless of the prompt`() {
        val device = ScannedDevice(device = null, type = BtType.CLASSIC, name = "Adapter")
        val ids = ids(granted = true, state = SettingsUiState(bondedDevices = listOf(device)))

        assertTrue(ids.any { it.startsWith("connection.device.") })
        assertFalse("connection.no_devices" in ids)
    }
}
