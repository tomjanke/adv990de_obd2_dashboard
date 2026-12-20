package de.adv990de.obd2.ui.settings

import de.adv990de.obd2.ui.UiText
import de.adv990de.obd2.ui.permission.BluetoothPermissionState
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Die Zeile "Demo" steht in `connectionRows` **ueber** den gekoppelten Geraeten und haengt nicht an der Geraeteliste: ohne Bluetooth-Berechtigung ist die Liste leer und der Fehler
 * steht daneben, die Demo-Zeile bleibt da (die Demo beruehrt keine Bluetooth-Schnittstelle).
 */
class ConnectionRowsDemoTest {

    private fun rows(state: SettingsUiState, bluetoothGranted: Boolean = true) = connectionRows(
        state, vm = mockk(), showAllBtDevices = false, watchdogTimeoutSeconds = 20, reconnectBaseDelaySeconds = 3,
        bluetoothPermission = BluetoothPermissionState { bluetoothGranted }, onGrantBluetooth = {}, onOpenAppSettings = {}, onConnect = {}, onOpenPairingHelp = {},
    )

    @Test
    fun `the demo row is the first row of the connection category`() {
        val ids = rows(SettingsUiState()).map { it.id }

        assertEquals("connection.demo", ids.first())
        assertTrue(ids.indexOf("connection.demo") < ids.indexOf("connection.paired_devices_title"))
    }

    @Test
    fun `the demo row stays when the device list failed for a missing Bluetooth permission`() {
        val state = SettingsUiState(bondedDevices = emptyList(), error = UiText.DynamicString("Bluetooth permission missing"))

        val ids = rows(state, bluetoothGranted = false).map { it.id }

        assertTrue("connection.demo" in ids)
        assertTrue("der Weg zur Berechtigung steht neben der Demo", "connection.bluetooth_permission_hint" in ids)
        assertEquals("connection.demo", ids.first())
    }

    @Test
    fun `there is exactly one demo row`() {
        assertEquals(1, rows(SettingsUiState()).count { it.id == "connection.demo" })
    }
}
