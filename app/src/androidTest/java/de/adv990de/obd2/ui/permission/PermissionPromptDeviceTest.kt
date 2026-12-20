package de.adv990de.obd2.ui.permission

import android.Manifest
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.bluetooth.BluetoothDeviceScanner
import de.adv990de.obd2.bluetooth.BluetoothException
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.settings.MAINTENANCE_REMINDER_SWITCH_TEST_TAG
import de.adv990de.obd2.ui.settings.SETTINGS_LIST_TEST_TAG
import de.adv990de.obd2.ui.settings.SettingsCategory
import de.adv990de.obd2.ui.settings.SettingsLayout
import de.adv990de.obd2.ui.settings.SettingsScreen
import io.mockk.coVerify
import io.mockk.every
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/**
 * Seit dem Demo-Modus gibt es kein globales Berechtigungstor mehr (`PermissionGate` ist weg; die frueheren Geraete-Tests prueften nur den Pfad "alles erteilt" und die Bausteine
 * des Sperrbildschirms): die App-Huelle ruft `AppNavHost` direkt (`NoGlobalPermissionGateSourceTest`, `AppNavHostDeviceTest` rendert das Dashboard ohne jede Berechtigungsabfrage), und die Bluetooth-Berechtigung wird in
 * Einstellungen → Verbindung gefragt.
 *
 * Getestet wird mit einem eingespielten Zustand und einem aufzeichnenden [PermissionRequester] statt des echten Dialogs: eine Berechtigung im Test zu entziehen beendet den Testprozess,
 * und der System-Dialog laesst sich nicht bedienen. Belegt ist damit, was die App an den Dialog uebergibt und was sie mit der Antwort tut — nicht der Dialog selbst.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class PermissionPromptDeviceTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue
    @JvmField
    val obdRepository: ObdRepository = idleObdRepository()

    @Inject
    lateinit var scanner: BluetoothDeviceScanner

    @Before
    fun setup() {
        hiltRule.inject()
        NotificationPromptMemory.askedThisProcess = false
    }

    @After
    fun resetMemory() {
        NotificationPromptMemory.askedThisProcess = false
    }

    private fun str(id: Int) = composeRule.activity.getString(id)

    /** Ein Anforderer, der aufzeichnet, was gefragt wird, und je nach [grant] erteilt (der Zustand aendert sich) oder ablehnt; danach ruft er den Rueckruf wie das System. */
    private class RecordingRequester(private val onAnswer: (Array<String>) -> Unit) : PermissionRequester {
        val asked = mutableListOf<List<String>>()
        override fun request(permissions: Array<String>, onResult: () -> Unit) {
            asked += permissions.toList()
            onAnswer(permissions)
            onResult()
        }
    }

    // ── der Baustein ─────────────────────────────────────────────────────────

    @Test
    fun prompt_firstAsk_showsExplanationAndOnlyTheGrantButton() {
        val state = BluetoothPermissionState { false }
        var grants = 0
        composeRule.setContent { MaterialTheme { BluetoothPermissionPrompt(state, onGrant = { grants++ }, onOpenSettings = {}) } }

        composeRule.onNodeWithText(str(R.string.permission_bt_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.permission_bt_rationale)).assertIsDisplayed()
        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_GRANT_TEST_TAG).assertIsDisplayed().assertHeightIsAtLeast(56.dp).performClick()
        assertEquals(1, grants)
        composeRule.onAllNodesWithTag(BLUETOOTH_PROMPT_SETTINGS_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun prompt_afterADenial_offersTheWayIntoTheAppSettings() {
        val state = BluetoothPermissionState { false }.also { it.onRequestResult() }
        var grants = 0
        var settings = 0
        composeRule.setContent { MaterialTheme { BluetoothPermissionPrompt(state, onGrant = { grants++ }, onOpenSettings = { settings++ }) } }

        composeRule.onNodeWithText(str(R.string.permission_settings_hint)).assertIsDisplayed()
        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_SETTINGS_TEST_TAG).assertIsDisplayed().assertHeightIsAtLeast(56.dp).performClick()
        assertEquals("der Settings-Knopf fragt nicht erneut", 0, grants)
        assertEquals(1, settings)
        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_GRANT_TEST_TAG).assertHeightIsAtLeast(56.dp).performClick()
        assertEquals(1, grants)
    }

    @Test
    fun prompt_isGoneOnceThePermissionIsGranted() {
        var granted = false
        val state = BluetoothPermissionState { granted }
        composeRule.setContent { MaterialTheme { BluetoothPermissionPrompt(state, onGrant = {}, onOpenSettings = {}) } }
        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_TEST_TAG).assertIsDisplayed()

        granted = true
        composeRule.runOnIdle { state.refresh() }

        composeRule.onAllNodesWithTag(BLUETOOTH_PROMPT_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun appSettingsIntent_pointsAtTheDetailsPageOfThisApp() {
        val intent = appSettingsIntent("de.adv990de.obd2")

        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        assertEquals("package:de.adv990de.obd2", intent.data.toString())
    }

    // ── Einstellungen → Verbindung ohne Berechtigung ─────────────────────────

    private fun launchConnection(state: BluetoothPermissionState, requester: PermissionRequester) {
        composeRule.setContent {
            SettingsScreen(
                navController = rememberNavController(),
                initialCategory = SettingsCategory.Connection,
                layoutOverride = SettingsLayout.Wide,
                bluetoothState = state,
                permissionRequester = requester,
            )
        }
        composeRule.waitForIdle()
    }

    @Test
    fun connectionCategory_withoutThePermission_showsThePromptAndTheDemoStaysUsable() {
        launchConnection(BluetoothPermissionState { false }, RecordingRequester { })

        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_GRANT_TEST_TAG).assertHeightIsAtLeast(56.dp)
        composeRule.onNodeWithText(str(R.string.demo_device_name)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.settings_no_paired_devices)).assertDoesNotExist()
    }

    @Test
    fun connectionCategory_withoutThePermission_saysNothingFailed_inTheCategoryOrAboveTheRows() {
        // Der Scanner wirft ohne Berechtigung PermissionDenied: der Bildschirm fragt ihn dann gar nicht (kein Fehlertext, keine "Verbindung fehlgeschlagen"-Zeile).
        every { scanner.bondedDevices(any()) } throws BluetoothException.PermissionDenied("BLUETOOTH_CONNECT")
        launchConnection(BluetoothPermissionState { false }, RecordingRequester { })

        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.obd_err_bluetooth_permission)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.settings_summary_connection_failed)).assertDoesNotExist()
    }

    @Test
    fun connectionCategory_grantButtonAsksBluetoothAndNotificationsInOneCall_andAGrantRemovesThePrompt() {
        var granted = false
        val requester = RecordingRequester { granted = true }
        launchConnection(BluetoothPermissionState { granted }, requester)

        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_GRANT_TEST_TAG).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(requestedPermissions().toList()), requester.asked)
        assertTrue("Bluetooth steht in der Anfrage", Manifest.permission.BLUETOOTH_CONNECT in requester.asked.single() || Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
        composeRule.onAllNodesWithTag(BLUETOOTH_PROMPT_TEST_TAG).assertCountEquals(0)
        assertTrue("die Frage nach den Benachrichtigungen gilt als gestellt", NotificationPromptMemory.askedThisProcess)
    }

    @Test
    fun connectionCategory_aDenialShowsTheWayIntoTheAppSettings() {
        launchConnection(BluetoothPermissionState { false }, RecordingRequester { })
        composeRule.onAllNodesWithTag(BLUETOOTH_PROMPT_SETTINGS_TEST_TAG).assertCountEquals(0)

        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_GRANT_TEST_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_SETTINGS_TEST_TAG).assertIsDisplayed().assertHeightIsAtLeast(56.dp)
    }

    // ── erstes Tippen auf ein Geraet ─────────────────────────────────────────

    private val adapter = ScannedDevice(device = null, type = BtType.CLASSIC, name = "PromptTestAdapter")

    /**
     * Ohne Berechtigung fragt der Bildschirm den Scanner gar nicht (seit `7caf569f`: keine Liste, kein Fehler) — es gibt also kein Geraet, auf das man vor der Frage tippen koennte; der
     * Weg zum ersten Verbinden ist: Frage ueber den Knopf der Zeile, nach dem Erteilen erscheint die Liste, ein Tippen verbindet ohne weitere Frage. (Vorher erwartete dieser Test die Liste
     * schon ohne Berechtigung; das widersprach der bewusst geaenderten Regel und `connectionCategory_withoutThePermission_saysNothingFailed_inTheCategoryOrAboveTheRows`.)
     */
    @Test
    fun withoutThePermission_noDeviceIsListed_andAfterTheGrantTheListAppearsAndATapConnects() {
        every { scanner.bondedDevices(any()) } returns listOf(adapter)
        var granted = false
        val requester = RecordingRequester { granted = true }
        launchConnection(BluetoothPermissionState { granted }, requester)

        composeRule.onNodeWithText(adapter.name).assertDoesNotExist()
        composeRule.onNodeWithTag(BLUETOOTH_PROMPT_GRANT_TEST_TAG).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { composeRule.onAllNodesWithText(adapter.name).fetchSemanticsNodes().isNotEmpty() }

        composeRule.onNodeWithText(adapter.name).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.settings_connect)).performClick()
        composeRule.waitForIdle()

        assertEquals("nur die eine Frage des Knopfs", 1, requester.asked.size)
        coVerify(timeout = 5_000) { obdRepository.connect(adapter) }
    }

    @Test
    fun tappingADeviceWithAllPermissionsAskedAlready_connectsAtOnce() {
        every { scanner.bondedDevices(any()) } returns listOf(adapter)
        NotificationPromptMemory.askedThisProcess = true
        val requester = RecordingRequester { }
        launchConnection(BluetoothPermissionState { true }, requester)

        composeRule.onNodeWithText(str(R.string.settings_connect)).performClick()
        composeRule.waitForIdle()

        assertTrue("keine Frage", requester.asked.isEmpty())
        coVerify(timeout = 5_000) { obdRepository.connect(adapter) }
    }

    @Test
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.TIRAMISU)
    fun tappingADeviceWhileTheNotificationsAreStillToBeAsked_asksOnlyThatBeforeConnecting() {
        assumeTrue("nur solange POST_NOTIFICATIONS fehlt", !notificationPermissionGranted(composeRule.activity))
        every { scanner.bondedDevices(any()) } returns listOf(adapter)
        val requester = RecordingRequester { }
        launchConnection(BluetoothPermissionState { true }, requester)

        composeRule.onNodeWithText(str(R.string.settings_connect)).performClick()
        composeRule.waitForIdle()

        assertEquals(1, requester.asked.size)
        coVerify(timeout = 5_000) { obdRepository.connect(adapter) }
    }

    // ── Wartungserinnerung ───────────────────────────────────────────────────

    @Test
    fun maintenanceReminderSwitch_whenSwitchedOn_asksForTheNotifications() {
        val requester = RecordingRequester { }
        val expectAsk = shouldAskNotifications(Build.VERSION.SDK_INT, notificationPermissionGranted(composeRule.activity), alreadyAskedThisProcess = false)
        composeRule.setContent {
            SettingsScreen(
                navController = rememberNavController(),
                initialCategory = SettingsCategory.Vehicle,
                layoutOverride = SettingsLayout.Wide,
                bluetoothState = BluetoothPermissionState { true },
                permissionRequester = requester,
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG).performScrollToNode(hasTestTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG))

        composeRule.onNodeWithTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG).performClick()
        // Der Schalter zeigt den gespeicherten Wert (DataStore, asynchron): waitForIdle wartet nicht auf den Schreibvorgang.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching { composeRule.onNodeWithTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG).assertIsOn() }.isSuccess
        }
        if (expectAsk) {
            assertEquals(listOf(listOf(Manifest.permission.POST_NOTIFICATIONS)), requester.asked)
            assertTrue(NotificationPromptMemory.askedThisProcess)
        } else {
            assertTrue("nichts zu fragen: ${requester.asked}", requester.asked.isEmpty())
        }
    }

    @Test
    fun maintenanceReminderSwitch_doesNotAskAgainInTheSameProcess() {
        NotificationPromptMemory.askedThisProcess = true
        val requester = RecordingRequester { }
        composeRule.setContent {
            SettingsScreen(
                navController = rememberNavController(),
                initialCategory = SettingsCategory.Vehicle,
                layoutOverride = SettingsLayout.Wide,
                bluetoothState = BluetoothPermissionState { true },
                permissionRequester = requester,
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG).performScrollToNode(hasTestTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG))

        composeRule.onNodeWithTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG).performClick()
        composeRule.waitForIdle()

        assertFalse(requester.asked.any { Manifest.permission.POST_NOTIFICATIONS in it })
    }
}
