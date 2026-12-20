package de.adv990de.obd2.ui.permission

import android.Manifest
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.bluetooth.shouldAutoConnect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Die reinen Entscheidungen hinter dem Wegfall des globalen Tors: wer verbindet von selbst, wer fragt die Benachrichtigungen, was der Zustand der Berechtigung wissen muss. */
class BluetoothPermissionStateTest {

    private val adapter = ScannedDevice(device = null, type = BtType.CLASSIC, name = "Adapter")

    // --- shouldAutoConnect ---

    @Test
    fun `auto-connect needs the permission for a real adapter`() {
        assertFalse(shouldAutoConnect(hasBluetoothPermission = false, savedDevice = adapter))
        assertTrue(shouldAutoConnect(hasBluetoothPermission = true, savedDevice = adapter))
    }

    @Test
    fun `auto-connect needs a saved device, permission or not`() {
        assertFalse(shouldAutoConnect(hasBluetoothPermission = true, savedDevice = null))
        assertFalse(shouldAutoConnect(hasBluetoothPermission = false, savedDevice = null))
    }

    @Test
    fun `the simulator and the demo touch no Bluetooth interface and need no permission`() {
        assertTrue(shouldAutoConnect(false, ScannedDevice(null, BtType.SIMULATOR, "OBD Sim")))
        assertTrue(shouldAutoConnect(false, ScannedDevice.demo("Demo")))
    }

    // --- shouldAskNotifications ---

    @Test
    fun `notifications are asked from API 33 while missing and not yet asked in this process`() {
        assertTrue(shouldAskNotifications(sdkInt = 33, granted = false, alreadyAskedThisProcess = false))
        assertTrue(shouldAskNotifications(sdkInt = 37, granted = false, alreadyAskedThisProcess = false))
    }

    @Test
    fun `notifications are not asked when granted, already asked in this process, or before API 33`() {
        assertFalse(shouldAskNotifications(sdkInt = 34, granted = true, alreadyAskedThisProcess = false))
        assertFalse(shouldAskNotifications(sdkInt = 34, granted = false, alreadyAskedThisProcess = true))
        assertFalse("vor API 33 gibt es die Berechtigung nicht", shouldAskNotifications(sdkInt = 32, granted = false, alreadyAskedThisProcess = false))
        assertFalse(shouldAskNotifications(sdkInt = 26, granted = false, alreadyAskedThisProcess = false))
    }

    // --- Zustand ---

    @Test
    fun `the state follows the system after refresh`() {
        var system = false
        val state = BluetoothPermissionState(read = { system })
        assertFalse(state.granted)

        system = true
        assertFalse("ohne refresh bleibt der Momentaufnahme-Wert", state.granted)
        state.refresh()
        assertTrue(state.granted)
    }

    @Test
    fun `a request answered without a grant is remembered as denied, a grant clears it`() {
        var system = false
        val state = BluetoothPermissionState(read = { system })
        assertFalse("vor der ersten Frage ist nichts abgelehnt", state.requestDenied)

        state.onRequestResult()
        assertTrue(state.requestDenied)
        assertFalse(state.granted)

        system = true
        state.onRequestResult()
        assertFalse(state.requestDenied)
        assertTrue(state.granted)
    }

    @Test
    fun `refresh after a grant in the system settings clears the denial`() {
        var system = false
        val state = BluetoothPermissionState(read = { system })
        state.onRequestResult()
        assertTrue(state.requestDenied)

        system = true
        state.refresh()
        assertFalse(state.requestDenied)
    }

    @Test
    fun `refresh alone never invents a denial`() {
        val state = BluetoothPermissionState(read = { false })
        state.refresh()
        assertFalse(state.requestDenied)
    }

    // --- der Dialog fragt Bluetooth und Benachrichtigungen in einem Aufruf ---

    @Test
    fun `the one request carries the Bluetooth permission and the notifications`() {
        assertEquals(
            listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.POST_NOTIFICATIONS),
            requestedPermissions(sdkInt = 34).toList(),
        )
    }

    // --- Schalter Wartungserinnerung ---

    @Test
    fun `switching the reminder on asks for the notifications when they are to be asked`() {
        val calls = mutableListOf<String>()
        handleReminderSwitch(on = true, askNotifications = true, setEnabled = { calls += "set:$it" }, requestNotifications = { calls += "ask" })
        assertEquals(listOf("set:true", "ask"), calls)
    }

    @Test
    fun `switching the reminder off never asks, and neither does an on without need`() {
        val calls = mutableListOf<String>()
        handleReminderSwitch(on = false, askNotifications = true, setEnabled = { calls += "set:$it" }, requestNotifications = { calls += "ask" })
        handleReminderSwitch(on = true, askNotifications = false, setEnabled = { calls += "set:$it" }, requestNotifications = { calls += "ask" })
        assertEquals(listOf("set:false", "set:true"), calls)
    }
}
