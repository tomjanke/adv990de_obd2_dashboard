package de.adv990de.obd2.ui.navigation

import android.Manifest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import de.adv990de.obd2.ui.tracks.TRACKS_START_TEST_TAG
import de.adv990de.obd2.ui.trips.TripsSection
import de.adv990de.obd2.ui.trips.tripsSectionTestTag
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.data.VehicleLogRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.logbook.LogEntry
import de.adv990de.obd2.logbook.LogType
import de.adv990de.obd2.ui.dashboard.OIL_BAR_STRIP_TEST_TAG
import de.adv990de.obd2.ui.logbook.LOGBOOK_SAVE_TEST_TAG
import de.adv990de.obd2.ui.pairing.PAIRING_HELP_TEST_TAG
import de.adv990de.obd2.ui.welcome.WELCOME_SKIP_TEST_TAG
import de.adv990de.obd2.ui.welcome.WELCOME_TEST_TAG
import de.adv990de.obd2.ui.welcome.WelcomeChoice
import de.adv990de.obd2.ui.welcome.welcomeChoiceTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import kotlinx.coroutines.flow.first
import de.adv990de.obd2.ui.logbook.LOG_ENTRY_ID_ARG
import de.adv990de.obd2.ui.logbook.LOG_STATS_TYPE_ARG
import de.adv990de.obd2.ui.logbook.LOGBOOK_STATS_LIST_TEST_TAG
import de.adv990de.obd2.ui.licenses.LICENSES_LIST_TEST_TAG
import de.adv990de.obd2.ui.settings.MAINTENANCE_LIST_TEST_TAG
import de.adv990de.obd2.ui.settings.CRASH_LOGS_EMPTY_TEST_TAG
import de.adv990de.obd2.ui.settings.SETTINGS_HOST_TEST_TAG
import de.adv990de.obd2.crash.CrashLogHeader
import de.adv990de.obd2.crash.CrashLogStore
import de.adv990de.obd2.crash.formatCrashLog
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.ui.transfer.TRANSFER_MODE_ARG
import de.adv990de.obd2.ui.transfer.TRANSFER_PART_ARG
import de.adv990de.obd2.ui.transfer.TRANSFER_PICK_ARG
import de.adv990de.obd2.ui.transfer.TRANSFER_PICK_TEST_TAG
import de.adv990de.obd2.ui.transfer.TRANSFER_SAVE_TEST_TAG
import de.adv990de.obd2.ui.transfer.TransferMode
import de.adv990de.obd2.transfer.DataPart
import de.adv990de.obd2.ui.vehicle.VehicleSection
import de.adv990de.obd2.ui.vehicle.vehicleSectionTestTag
import io.mockk.every
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import javax.inject.Inject

/**
 * Der echte [AppNavHost]: jeder [Screen] hat eine Route UND ein Ziel, das tatsaechlich seinen Bildschirm zeigt. Ein Screen ohne `composable(...)` im Host liesse die App beim
 * Navigieren abstuerzen (`IllegalArgumentException: route cannot be found`), und kein anderer Test komponiert den Host selbst — `MainActivity` ist der einzige Aufrufer.
 *
 * **Neuer Screen = Compilerfehler hier:** beide `when` ueber [Screen] sind erschoepfend (sealed), ein neuer Screen zwingt dazu, seine Route und ein erkennbares Merkmal
 * seines Bildschirms einzutragen.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class AppNavHostDeviceTest {

    // Das Nachfahren fragt beim ersten Oeffnen den genauen Standort an (TrackFollowScreen): ohne erteilte Berechtigung legt sich der Systemdialog vor die Test-Activity,
    // und der Test findet keine Compose-Oberflaeche mehr ("No compose hierarchies found"). Erteilt wird nur der Test-App (Debug-Variante), nie der Release-App.
    @get:Rule(order = 0) val permissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    @get:Rule(order = 1) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 2) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository {
        every { supportedPidIds } returns MutableStateFlow(null)
        every { lastConnectedDevice } returns MutableStateFlow(null)
    }

    @Inject lateinit var logbook: VehicleLogRepository

    @Inject lateinit var crashStore: CrashLogStore

    @Inject lateinit var appPreferences: AppPreferences

    private lateinit var navController: NavHostController

    @Before fun setup() {
        hiltRule.inject()
        crashStore.deleteAll()
    }

    @org.junit.After fun cleanCrashReports() = crashStore.deleteAll()

    private fun seedCrashReport(atMillis: Long = System.currentTimeMillis()) {
        val header = CrashLogHeader("1.60.0", 37, "Test Phone", atMillis, 5, "main")
        crashStore.write(formatCrashLog(header, IllegalStateException("boom")), atMillis)
    }

    private fun showHost(showWelcomeAtStart: Boolean = false) {
        composeRule.setContent {
            val controller = rememberNavController()
            navController = controller
            AppNavHost(controller, showWelcomeAtStart = showWelcomeAtStart)
        }
        composeRule.waitForIdle()
    }

    private fun string(id: Int) = composeRule.activity.getString(id)

    /** Die Route, mit der der Screen geoeffnet wird (die Eintragsseite und die Detailseite brauchen ein Argument). */
    private fun routeToOpen(screen: Screen): String = when (screen) {
        Screen.Dashboard -> Screen.Dashboard.route
        Screen.FreezeFrame -> Screen.FreezeFrame.route
        Screen.Vehicle -> Screen.Vehicle.route
        Screen.TripsAndFaults -> Screen.TripsAndFaults.route
        Screen.Settings -> Screen.Settings.route
        Screen.AppInfo -> Screen.AppInfo.route
        Screen.AppLogs -> Screen.AppLogs.route
        Screen.CrashReports -> Screen.CrashReports.route
        Screen.GearSettings -> Screen.GearSettings.route
        Screen.Licenses -> Screen.Licenses.route
        Screen.MaintenanceIntervals -> Screen.MaintenanceIntervals.route
        Screen.PairingHelp -> Screen.PairingHelp.route
        Screen.Welcome -> Screen.Welcome.route
        Screen.LogEntry -> Screen.LogEntry.routeFor(0)
        Screen.LogbookStats -> Screen.LogbookStats.routeFor(LogType.FUEL)
        Screen.DataTransfer -> Screen.DataTransfer.routeFor()
        // Ohne Track mit dieser Id zeigt die Ansicht ihren eigenen Hinweis.
        Screen.TrackDetail -> Screen.TrackDetail.routeFor(0)
        Screen.TrackFollow -> Screen.TrackFollow.routeFor(0)
    }

    /** Ein Merkmal, das nur dieser Bildschirm hat — kein Text, den auch das Hauptmenue traegt (Beschriftung und Titel koennen gleich lauten). */
    private fun assertShows(screen: Screen) {
        when (screen) {
            Screen.Dashboard -> composeRule.onNodeWithTag(OIL_BAR_STRIP_TEST_TAG).assertIsDisplayed()
            Screen.FreezeFrame -> composeRule.onNodeWithText(string(R.string.freeze_frame_title)).assertIsDisplayed()
            Screen.Vehicle -> composeRule.onNodeWithTag(vehicleSectionTestTag(VehicleSection.Logbook)).assertIsDisplayed()
            Screen.TripsAndFaults -> composeRule.onNodeWithTag(tripsSectionTestTag(TripsSection.Trips)).assertIsDisplayed()
            Screen.Settings -> composeRule.onNodeWithTag(SETTINGS_HOST_TEST_TAG).assertIsDisplayed() // either layout: the category list or the two panes
            Screen.AppInfo -> composeRule.onNodeWithText(string(R.string.app_info_title)).assertIsDisplayed()
            Screen.AppLogs -> composeRule.onNodeWithText(string(R.string.app_logs_title)).assertIsDisplayed()
            // Der Speicher ist leer (der Test raeumt ihn): der Leerzustand erscheint, sobald die Liste gelesen ist (auf einem anderen Thread).
            Screen.CrashReports -> {
                composeRule.waitUntilExactlyOneExists(hasTestTag(CRASH_LOGS_EMPTY_TEST_TAG), 5_000)
                composeRule.onNodeWithTag(CRASH_LOGS_EMPTY_TEST_TAG).assertIsDisplayed()
            }
            Screen.GearSettings -> composeRule.onNodeWithText(string(R.string.gear_settings_title)).assertIsDisplayed()
            Screen.Licenses -> composeRule.onNodeWithTag(LICENSES_LIST_TEST_TAG).assertIsDisplayed()
            Screen.MaintenanceIntervals -> composeRule.onNodeWithTag(MAINTENANCE_LIST_TEST_TAG).assertIsDisplayed()
            Screen.PairingHelp -> composeRule.onNodeWithTag(PAIRING_HELP_TEST_TAG).assertIsDisplayed()
            Screen.Welcome -> composeRule.onNodeWithTag(WELCOME_TEST_TAG).assertIsDisplayed()
            // Der Knopf steht am Ende des scrollbaren Formulars: im Querformat (448 dp hoch) liegt er unter dem Rand — erst hinscrollen, dann pruefen.
            Screen.LogEntry -> composeRule.onNodeWithTag(LOGBOOK_SAVE_TEST_TAG).performScrollTo().assertIsDisplayed()
            Screen.LogbookStats -> composeRule.onNodeWithTag(LOGBOOK_STATS_LIST_TEST_TAG).assertIsDisplayed()
            Screen.DataTransfer -> composeRule.onNodeWithTag(TRANSFER_SAVE_TEST_TAG).performScrollTo().assertIsDisplayed()
            Screen.TrackDetail, Screen.TrackFollow -> composeRule.onNodeWithText(string(R.string.track_detail_not_found)).assertIsDisplayed()
        }
    }

    private val allScreens = listOf(
        Screen.Dashboard, Screen.FreezeFrame, Screen.Vehicle, Screen.TripsAndFaults, Screen.Settings, Screen.AppInfo,
        Screen.AppLogs, Screen.CrashReports, Screen.GearSettings, Screen.Licenses, Screen.MaintenanceIntervals, Screen.LogEntry, Screen.LogbookStats,
        Screen.PairingHelp, Screen.Welcome, Screen.DataTransfer, Screen.TrackDetail, Screen.TrackFollow,
    )

    private fun navigateTo(route: String) {
        composeRule.runOnUiThread { navController.navigate(route) }
        composeRule.waitForIdle()
    }

    @Test
    fun theAppStartsOnTheDashboard() {
        showHost()

        assertEquals(Screen.Dashboard.route, navController.currentDestination?.route)
        assertShows(Screen.Dashboard)
    }

    private fun onboardingDone(): Boolean = runBlocking { appPreferences.onboardingDone.first() }

    private fun assertNoBottomBar() = composeRule.onNodeWithText(string(R.string.nav_exit)).assertDoesNotExist()

    @Test
    fun aFreshInstallStartsWithTheWelcomeScreen_noBar_noDashboard() {
        showHost(showWelcomeAtStart = true)

        composeRule.onNodeWithTag(WELCOME_TEST_TAG).assertIsDisplayed()
        assertNoBottomBar()
        composeRule.onNodeWithTag(OIL_BAR_STRIP_TEST_TAG).assertDoesNotExist()
        assertEquals("nothing chosen yet: nothing stored", false, onboardingDone())
    }

    @Test
    fun skippingEndsOnTheDashboardWithTheBar_andStoresThatItIsDone() {
        showHost(showWelcomeAtStart = true)

        composeRule.onNodeWithTag(WELCOME_SKIP_TEST_TAG).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(OIL_BAR_STRIP_TEST_TAG), 5_000)

        assertEquals(Screen.Dashboard.route, navController.currentDestination?.route)
        composeRule.onNodeWithText(string(R.string.nav_exit)).assertIsDisplayed()
        composeRule.waitUntil(5_000) { onboardingDone() }
    }

    @Test
    fun theAdapterWayOpensThePairingHelpOnTopOfTheDashboard() {
        showHost(showWelcomeAtStart = true)

        composeRule.onNodeWithTag(welcomeChoiceTestTag(WelcomeChoice.Adapter)).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(PAIRING_HELP_TEST_TAG), 5_000)

        assertEquals(Screen.PairingHelp.route, navController.currentDestination?.route)
        composeRule.waitUntil(5_000) { onboardingDone() }
        // Zurueck fuehrt zum Dashboard (der Stapel ist der eines normalen Starts), nicht zum Willkommensbildschirm.
        composeRule.runOnUiThread { navController.popBackStack() }
        composeRule.waitForIdle()
        assertEquals(Screen.Dashboard.route, navController.currentDestination?.route)
    }

    @Test
    fun theLogbookWayOpensTheLogbookOfTheVehicleTab() {
        showHost(showWelcomeAtStart = true)

        composeRule.onNodeWithTag(welcomeChoiceTestTag(WelcomeChoice.LogbookOnly)).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(vehicleSectionTestTag(VehicleSection.Logbook)), 5_000)

        assertEquals(Screen.Vehicle.route, navController.currentDestination?.route)
        composeRule.onNodeWithTag(vehicleSectionTestTag(VehicleSection.Logbook)).assertIsSelected()
        composeRule.waitUntil(5_000) { onboardingDone() }
    }

    @Test
    fun theDemoWayAsksForTheDemoAndEndsOnTheDashboardEvenIfItDoesNotStart() {
        // Der Test-Adapter ist eine Attrappe: die Demo laeuft dort nie (isDemo bleibt falsch), der Weg wartet die Frist ab und fuehrt trotzdem zum Dashboard.
        showHost(showWelcomeAtStart = true)

        composeRule.onNodeWithTag(welcomeChoiceTestTag(WelcomeChoice.Demo)).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(OIL_BAR_STRIP_TEST_TAG), 10_000)

        io.mockk.coVerify { obdRepository.connectIfDisconnected(match { it.type == de.adv990de.obd2.bluetooth.BtType.DEMO }) }
        assertEquals(Screen.Dashboard.route, navController.currentDestination?.route)
        composeRule.waitUntil(5_000) { onboardingDone() }
    }

    @Test
    fun theIntroductionPageOpenedFromTheSettingsHasNoBar_hasABackArrow_andLeavesTheFlagAlone() {
        showHost()
        navigateTo(Screen.Settings.route)
        navigateTo(Screen.Welcome.route)

        assertShows(Screen.Welcome)
        assertNoBottomBar()
        composeRule.onNodeWithContentDescription(string(R.string.nav_back_desc)).performClick()
        composeRule.waitForIdle()

        assertEquals(Screen.Settings.route, navController.currentDestination?.route)
        assertEquals("looking at it again changes nothing", false, onboardingDone())
    }

    private fun leaveTheIntroductionPageWith(choice: WelcomeChoice, expectedRoute: String) {
        showHost()
        navigateTo(Screen.Settings.route)
        navigateTo(Screen.Welcome.route)

        composeRule.onNodeWithTag(welcomeChoiceTestTag(choice)).performClick()
        // Der Weg "Demo" wartet auf die Demo (hier eine Attrappe: bis zur Frist), die anderen sind sofort da.
        try {
            composeRule.waitUntil(10_000) { navController.currentDestination?.route == expectedRoute }
        } catch (e: androidx.compose.ui.test.ComposeTimeoutException) {
            throw AssertionError("route=${navController.currentDestination?.route} stack=${navController.currentBackStack.value.map { it.destination.route }}", e)
        }
        composeRule.waitForIdle()

        // "Mehr": die Einstellungen, nie wieder die Willkommensseite (ein Reiterwechsel darf sie nicht als Zustand des Reiters Einstellungen sichern).
        composeRule.onNodeWithText(string(R.string.nav_more)).performClick()
        composeRule.waitForIdle()
        assertEquals(Screen.Settings.route, navController.currentDestination?.route)
        composeRule.onNodeWithTag(WELCOME_TEST_TAG).assertDoesNotExist()
        assertShows(Screen.Settings)
    }

    @Test
    fun afterTheLogbookWayOfTheIntroductionPage_theMoreTabShowsTheSettingsNotTheIntroductionAgain() {
        leaveTheIntroductionPageWith(WelcomeChoice.LogbookOnly, Screen.Vehicle.route)
    }

    @Test
    fun afterTheDemoWayOfTheIntroductionPage_theMoreTabShowsTheSettingsNotTheIntroductionAgain() {
        leaveTheIntroductionPageWith(WelcomeChoice.Demo, Screen.Dashboard.route)
    }

    @Test
    fun skippingTheIntroductionPageGoesBackWhereItCameFrom_andMarksItDone() {
        showHost()
        navigateTo(Screen.Settings.route)
        navigateTo(Screen.Welcome.route)

        composeRule.onNodeWithTag(WELCOME_SKIP_TEST_TAG).performClick()
        composeRule.waitForIdle()

        assertEquals(Screen.Settings.route, navController.currentDestination?.route)
        composeRule.waitUntil(5_000) { onboardingDone() }
    }

    @Test
    fun everyScreenOfTheAppIsRegisteredInTheHostAndShowsItsOwnContent() {
        showHost()

        for (screen in allScreens) {
            navigateTo(routeToOpen(screen))
            try {
                assertShows(screen)
            } catch (e: AssertionError) {
                throw AssertionError("Screen ${screen.route} zeigt seinen Bildschirm nicht: ${e.message}", e)
            }
            assertEquals("die Zielroute von ${screen.route}", screen.route, navController.currentDestination?.route)
        }
    }

    @Test
    fun backFromASubPageReturnsToThePageItCameFrom() {
        showHost()
        navigateTo(Screen.Settings.route)
        navigateTo(Screen.GearSettings.route)

        composeRule.runOnUiThread { navController.popBackStack() }
        composeRule.waitForIdle()

        assertEquals(Screen.Settings.route, navController.currentDestination?.route)
        assertShows(Screen.Settings)
    }

    @Test
    fun backFromTheFreezeFrameReturnsToTheSectionItCameFrom() {
        showHost()
        navigateTo(Screen.Vehicle.route)
        composeRule.onNodeWithTag(vehicleSectionTestTag(VehicleSection.Current)).performClick()
        composeRule.waitForIdle()
        navigateTo(Screen.FreezeFrame.route)
        assertShows(Screen.FreezeFrame)

        composeRule.runOnUiThread { navController.popBackStack() }
        composeRule.waitForIdle()

        assertEquals(Screen.Vehicle.route, navController.currentDestination?.route)
        composeRule.onNodeWithTag(vehicleSectionTestTag(VehicleSection.Current)).assertIsSelected()
    }

    @Test
    fun backFromATrackReturnsToTheTracksSegment() {
        showHost()
        navigateTo(Screen.TripsAndFaults.route)
        composeRule.onNodeWithTag(tripsSectionTestTag(TripsSection.Tracks)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(TRACKS_START_TEST_TAG).assertIsDisplayed()
        navigateTo(Screen.TrackDetail.routeFor(0))
        assertShows(Screen.TrackDetail)

        composeRule.runOnUiThread { navController.popBackStack() }
        composeRule.waitForIdle()

        assertEquals(Screen.TripsAndFaults.route, navController.currentDestination?.route)
        composeRule.onNodeWithTag(tripsSectionTestTag(TripsSection.Tracks)).assertIsSelected()
        composeRule.onNodeWithTag(TRACKS_START_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun tracksAreTwoTapsAwayFromTheTripsTab() {
        showHost()

        // Tap 1: der Reiter "Fahrten" im Hauptmenue. Tap 2: das Segment "Tracks".
        composeRule.onNodeWithText(string(R.string.nav_trips)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(tripsSectionTestTag(TripsSection.Tracks)).performClick()
        composeRule.waitForIdle()

        assertEquals(Screen.TripsAndFaults.route, navController.currentDestination?.route)
        composeRule.onNodeWithTag(TRACKS_START_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun theLogEntryPageTakesItsIdFromTheRoute() {
        // Eine echte Zeile: fuer eine unbekannte Id geht die Seite zurueck (s. der naechste Test).
        val id = runBlocking {
            logbook.save(LogEntry(type = LogType.OIL, date = LocalDate.of(2026, 10, 1), odometerKm = 1_000, amountMl = 250, fullTank = null, costCents = null, note = null, brand = null))
        }
        showHost()

        navigateTo(Screen.LogEntry.routeFor(id))

        assertEquals(id, navController.currentBackStackEntry?.arguments?.getLong(LOG_ENTRY_ID_ARG))
        assertShows(Screen.LogEntry)
    }

    @Test
    fun aLogEntryIdThatDoesNotExistLeadsBackToThePageTheUserCameFrom() {
        showHost()

        navigateTo(Screen.LogEntry.routeFor(424_242))

        assertEquals("nichts zu bearbeiten: zurueck zum Dashboard", Screen.Dashboard.route, navController.currentDestination?.route)
        assertShows(Screen.Dashboard)
    }

    @Test
    fun theStatsPageTakesItsTypeFromTheRoute() {
        showHost()

        navigateTo(Screen.LogbookStats.routeFor(LogType.OIL))

        assertEquals(LogType.OIL.name, navController.currentBackStackEntry?.arguments?.getString(LOG_STATS_TYPE_ARG))
        assertShows(Screen.LogbookStats)
    }

    @Test
    fun theDataTransferPageTakesItsArgumentsFromTheRoute() {
        showHost()

        navigateTo(Screen.DataTransfer.routeFor(TransferMode.IMPORT, DataPart.TRIPS))

        val arguments = navController.currentBackStackEntry?.arguments
        assertEquals("import", arguments?.getString(TRANSFER_MODE_ARG))
        assertEquals(DataPart.TRIPS.name, arguments?.getString(TRANSFER_PART_ARG))
        assertEquals(false, arguments?.getBoolean(TRANSFER_PICK_ARG))
        // Modus „Importieren“: der Knopf „Datei wählen“ steht da, nicht die Export-Knoepfe.
        composeRule.onNodeWithTag(TRANSFER_PICK_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun theDataTransferPageOpensWithoutArgumentsAsAnExport() {
        showHost()

        navigateTo(Screen.DataTransfer.routeFor())

        val arguments = navController.currentBackStackEntry?.arguments
        assertEquals("export", arguments?.getString(TRANSFER_MODE_ARG))
        assertEquals("", arguments?.getString(TRANSFER_PART_ARG))
        assertShows(Screen.DataTransfer)
    }

    @Test
    fun aNewCrashReportShowsTheNoticeAndItsActionOpensThePage() {
        seedCrashReport()
        showHost()

        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.crash_logs_notice)), 5_000)
        composeRule.onNodeWithText(string(R.string.crash_logs_notice_action)).performClick()
        composeRule.waitForIdle()

        assertEquals(Screen.CrashReports.route, navController.currentDestination?.route)
    }

    @Test
    fun anAlreadySeenCrashReportShowsNoNotice() {
        val at = System.currentTimeMillis()
        seedCrashReport(at)
        kotlinx.coroutines.runBlocking { appPreferences.setCrashLogLastSeenMs(at) }
        showHost()

        Thread.sleep(1_500) // the list is read on another thread; give a wrong notice the time to appear
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodes(hasText(string(R.string.crash_logs_notice))).fetchSemanticsNodes().size)
    }
}
