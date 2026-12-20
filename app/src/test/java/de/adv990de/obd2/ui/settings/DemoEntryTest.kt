package de.adv990de.obd2.ui.settings

import de.adv990de.obd2.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Wann die Demo gestartet werden darf: nur bei voellig freiem Zustand — ein echtes Fahrzeug wird nie versehentlich getrennt. */
class DemoEntryTest {

    @Test
    fun `nothing connected, nothing connecting, nothing reconnecting leaves the demo free`() {
        assertNull(demoStartBlockedReason(isConnected = false, isConnecting = false, isReconnecting = false))
    }

    @Test
    fun `a standing connection blocks the demo`() {
        assertEquals(DemoBlock.Connected, demoStartBlockedReason(isConnected = true, isConnecting = false, isReconnecting = false))
    }

    @Test
    fun `an attempt to connect blocks the demo`() {
        assertEquals(DemoBlock.Connecting, demoStartBlockedReason(isConnected = false, isConnecting = true, isReconnecting = false))
    }

    @Test
    fun `a running reconnect blocks the demo`() {
        assertEquals(DemoBlock.Reconnecting, demoStartBlockedReason(isConnected = false, isConnecting = false, isReconnecting = true))
    }

    @Test
    fun `a standing connection is named before the other two reasons`() {
        assertEquals(DemoBlock.Connected, demoStartBlockedReason(isConnected = true, isConnecting = true, isReconnecting = true))
        assertEquals(DemoBlock.Connecting, demoStartBlockedReason(isConnected = false, isConnecting = true, isReconnecting = true))
    }

    @Test
    fun `every block has its own text`() {
        val texts = DemoBlock.entries.map { it.messageRes }
        assertEquals(texts.size, texts.toSet().size)
        assertEquals(R.string.demo_start_blocked_connected, DemoBlock.Connected.messageRes)
        assertEquals(R.string.demo_start_blocked_connecting, DemoBlock.Connecting.messageRes)
        assertEquals(R.string.demo_start_blocked_reconnecting, DemoBlock.Reconnecting.messageRes)
        assertNotEquals(0, texts.first())
    }
}
