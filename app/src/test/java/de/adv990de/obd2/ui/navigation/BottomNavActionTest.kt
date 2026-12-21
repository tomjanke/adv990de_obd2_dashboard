package de.adv990de.obd2.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [bottomNavAction]: what a tap on a bottom-navigation tab does, given the route the user is on.
 *
 * The bug this pins down (found on the Pixel, 2026-10-12): on a sub-page (App-Info, Getriebe, ...) the
 * Settings tab is highlighted, and tapping it again did nothing — `navigate(..., restoreState = true)`
 * restored the very back stack the tap had just saved, so the user could not get back to the tab's
 * start page. A re-tap on the highlighted tab must go to the tab's start page.
 */
class BottomNavActionTest {

    @Test
    fun `tapping the tab you are on at its start page does nothing`() {
        for (tab in listOf(Screen.Dashboard, Screen.Vehicle, Screen.TripsAndFaults, Screen.Settings)) {
            assertEquals("tab ${tab.route}", BottomNavAction.Ignore, bottomNavAction(tab.route, tab))
        }
    }

    @Test
    fun `tapping the Settings tab on a settings sub-page returns to the Settings start page`() {
        for (route in listOf(
            Screen.AppInfo.route,
            Screen.AppLogs.route,
            Screen.GearSettings.route,
            Screen.Licenses.route,
            Screen.PairingHelp.route,
        )) {
            assertEquals("from $route", BottomNavAction.PopToTabRoot, bottomNavAction(route, Screen.Settings))
        }
    }

    @Test
    fun `tapping the Fahrzeug tab on the freeze frame page returns to its start page`() {
        assertEquals(BottomNavAction.PopToTabRoot, bottomNavAction(Screen.FreezeFrame.route, Screen.Vehicle))
        assertEquals(BottomNavAction.Ignore, bottomNavAction(Screen.Vehicle.route, Screen.Vehicle))
    }

    @Test
    fun `tapping the Fahrten tab on the freeze frame page switches tabs - the page belongs to Fahrzeug`() {
        assertEquals(BottomNavAction.SwitchTab, bottomNavAction(Screen.FreezeFrame.route, Screen.TripsAndFaults))
    }

    @Test
    fun `tapping another tab switches tabs - from a start page and from a sub-page`() {
        assertEquals(BottomNavAction.SwitchTab, bottomNavAction(Screen.Dashboard.route, Screen.TripsAndFaults))
        assertEquals(BottomNavAction.SwitchTab, bottomNavAction(Screen.AppInfo.route, Screen.Dashboard))
        assertEquals(BottomNavAction.SwitchTab, bottomNavAction(Screen.FreezeFrame.route, Screen.Settings))
    }

    @Test
    fun `an unknown or missing route has no tab - every tap switches`() {
        assertEquals(BottomNavAction.SwitchTab, bottomNavAction(null, Screen.Dashboard))
        assertEquals(BottomNavAction.SwitchTab, bottomNavAction("somewhere_else", Screen.Settings))
    }

    @Test
    fun `the bar is hidden on the welcome screen and nowhere else`() {
        assertFalse(bottomNavVisible(Screen.Welcome.route))
        for (screen in listOf(Screen.Dashboard, Screen.Vehicle, Screen.TripsAndFaults, Screen.Settings, Screen.PairingHelp, Screen.AppInfo)) {
            assertTrue("bar on ${screen.route}", bottomNavVisible(screen.route))
        }
        assertTrue("no route yet (graph not set): the bar decides nothing", bottomNavVisible(null))
    }
}
