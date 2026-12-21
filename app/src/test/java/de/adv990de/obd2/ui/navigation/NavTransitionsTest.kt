package de.adv990de.obd2.ui.navigation

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Welche Art Uebergang der NavHost zwischen zwei Zielen spielt ([navTransitionKind], rein): innerhalb eines Reiters schiebt sich die Unterseite
 * (220 ms), zwischen Reitern ueberblendet es (150 ms). Die Zuordnung zum Reiter ist [parentTab] — es gibt keine zweite Tabelle.
 */
class NavTransitionsTest {

    private val allScreens: List<Screen> = listOf(
        Screen.Dashboard, Screen.FreezeFrame, Screen.Vehicle, Screen.TripsAndFaults, Screen.Settings, Screen.AppInfo, Screen.AppLogs, Screen.CrashReports,
        Screen.GearSettings, Screen.Licenses, Screen.MaintenanceIntervals, Screen.LogEntry, Screen.LogbookStats, Screen.TrackDetail,
        Screen.TrackFollow, Screen.DataTransfer, Screen.PairingHelp, Screen.Welcome,
    )

    @Test
    fun sameTabIsAPageTransition() {
        assertEquals(NavTransitionKind.PageForward, navTransitionKind(Screen.Vehicle.route, Screen.FreezeFrame.route, isPop = false))
        assertEquals(NavTransitionKind.PageForward, navTransitionKind(Screen.TripsAndFaults.route, Screen.TrackDetail.route, isPop = false))
        assertEquals(NavTransitionKind.PageForward, navTransitionKind(Screen.Settings.route, Screen.AppInfo.route, isPop = false))
        // Von einer Unterseite zu einer Schwesterseite desselben Reiters.
        assertEquals(NavTransitionKind.PageForward, navTransitionKind(Screen.TrackDetail.route, Screen.TrackFollow.route, isPop = false))
    }

    @Test
    fun differentTabsFade() {
        assertEquals(NavTransitionKind.TabFade, navTransitionKind(Screen.Dashboard.route, Screen.TripsAndFaults.route, isPop = false))
        assertEquals(NavTransitionKind.TabFade, navTransitionKind(Screen.Vehicle.route, Screen.Settings.route, isPop = false))
        assertEquals(NavTransitionKind.TabFade, navTransitionKind(Screen.Dashboard.route, Screen.TrackFollow.route, isPop = false))
        assertEquals(NavTransitionKind.TabFade, navTransitionKind(Screen.AppInfo.route, Screen.Vehicle.route, isPop = false))
    }

    @Test
    fun popInTheSameTabIsPageBack() {
        assertEquals(NavTransitionKind.PageBack, navTransitionKind(Screen.FreezeFrame.route, Screen.Vehicle.route, isPop = true))
        assertEquals(NavTransitionKind.PageBack, navTransitionKind(Screen.AppInfo.route, Screen.Settings.route, isPop = true))
        assertEquals(NavTransitionKind.PageBack, navTransitionKind(Screen.TrackFollow.route, Screen.TrackDetail.route, isPop = true))
    }

    @Test
    fun popAcrossTabsFades() {
        assertEquals(NavTransitionKind.TabFade, navTransitionKind(Screen.TripsAndFaults.route, Screen.Dashboard.route, isPop = true))
        assertEquals(NavTransitionKind.TabFade, navTransitionKind(Screen.AppInfo.route, Screen.Dashboard.route, isPop = true))
    }

    @Test
    fun unknownRoutesFade() {
        assertEquals(NavTransitionKind.TabFade, navTransitionKind(null, Screen.Vehicle.route, isPop = false))
        assertEquals(NavTransitionKind.TabFade, navTransitionKind(Screen.Vehicle.route, null, isPop = false))
        assertEquals(NavTransitionKind.TabFade, navTransitionKind(null, null, isPop = true))
        assertEquals(NavTransitionKind.TabFade, navTransitionKind("nowhere", "nowhere", isPop = false))
        assertEquals(NavTransitionKind.TabFade, navTransitionKind("nowhere", Screen.Vehicle.route, isPop = true))
    }

    @Test
    fun everyScreenHasADefinedKind() {
        // Die Liste im Test ist vollstaendig: jedes `object … : Screen(` aus Screen.kt steht darin.
        val declared = Regex("""object\s+(\w+)\s*:\s*Screen\(""").findAll(File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/navigation/Screen.kt").readText())
            .map { it.groupValues[1] }.toSet()
        assertEquals(declared, allScreens.map { it::class.simpleName }.toSet())

        for (from in allScreens) for (to in allScreens) for (isPop in listOf(false, true)) {
            val kind = navTransitionKind(from.route, to.route, isPop)
            assertNotNull("${from.route} -> ${to.route}", kind)
            val sameTab = parentTab(from.route) != null && parentTab(from.route) == parentTab(to.route)
            val expected = when {
                !sameTab -> NavTransitionKind.TabFade
                isPop -> NavTransitionKind.PageBack
                else -> NavTransitionKind.PageForward
            }
            assertEquals("${from.route} -> ${to.route} pop=$isPop", expected, kind)
        }
    }

    @Test
    fun durationsAre220And150() {
        assertEquals(220, PAGE_SLIDE_MS)
        assertEquals(150, TAB_FADE_MS)
        assertTrue(TAB_FADE_MS < PAGE_SLIDE_MS)
    }
}
