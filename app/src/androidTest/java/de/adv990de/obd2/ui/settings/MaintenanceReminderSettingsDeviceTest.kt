package de.adv990de.obd2.ui.settings

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.permission.PermissionRequester
import de.adv990de.obd2.ui.theme.AppTypography
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/**
 * Die Zeile „Wartungserinnerung“ in der Kategorie „Fahrzeug & Tank“: Schalter (Standard aus, schreibt den Schlüssel), Mindesthöhe 64 dp und die Hinweiszeile bei gesperrten Benachrichtigungen.
 * Die Seite läuft mit den echten ViewModels und dem Test-DataStore; die Hinweiszeile unter echten Systembedingungen folgt dem Zustand des Geräts (die Berechtigung zu entziehen beendete den
 * Testprozess), mit festen Eingaben steht sie in der zustandslosen `vehicleRows`.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class MaintenanceReminderSettingsDeviceTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue
    @JvmField
    val obdRepository: ObdRepository = idleObdRepository()

    @Inject
    lateinit var appPreferences: AppPreferences

    @Before
    fun setup() {
        hiltRule.inject()
    }

    private fun list() = composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG)

    private fun rowExists(testTag: String): Boolean = runCatching { list().performScrollToNode(hasTestTag(testTag)) }.isSuccess

    private fun launchVehicleCategory() {
        // Das Einschalten fragt seit dem Demo-Modus nach den Benachrichtigungen; der echte Anforderer oeffnete den Systemdialog, der sich vor die Test-Activity legt ("No compose
        // hierarchies found") und fuer die folgenden Tests liegen bliebe. Ein Anforderer, der sofort ohne Erteilung antwortet (wie "Ablehnen"); die Frage selbst prueft PermissionPromptDeviceTest.
        composeRule.setContent {
            SettingsScreen(
                navController = rememberNavController(),
                initialCategory = SettingsCategory.Vehicle,
                layoutOverride = SettingsLayout.Wide,
                permissionRequester = PermissionRequester { _, onResult -> onResult() },
            )
        }
        composeRule.waitForIdle()
    }

    private fun stored(): Boolean = runBlocking { appPreferences.maintenanceRemindersEnabled.first() }

    @Test
    fun theSwitchIsInTheVehicleCategory_offByDefault_andAtLeast64dpTall() {
        launchVehicleCategory()

        assertTrue(rowExists(MAINTENANCE_REMINDER_SWITCH_TEST_TAG))
        composeRule.onNodeWithTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG).assertIsDisplayed().assertIsOff().assertHeightIsAtLeast(64.dp)
        assertFalse("the reminder is opt-in", stored())
    }

    @Test
    fun switchingItOnWritesTheKeyAndSwitchingItOffClearsIt() {
        launchVehicleCategory()
        list().performScrollToNode(hasTestTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG))

        composeRule.onNodeWithTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { stored() }
        composeRule.onNodeWithTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG).assertIsOn()

        composeRule.onNodeWithTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { !stored() }
        composeRule.onNodeWithTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG).assertIsOff()
    }

    @Test
    fun theHintOnThePageFollowsTheRealNotificationStateOfTheDevice() {
        runBlocking { appPreferences.setMaintenanceRemindersEnabled(true) }
        launchVehicleCategory()
        val enabled = NotificationManagerCompat.from(composeRule.activity).areNotificationsEnabled()

        assertEquals("hint does not match the device (notifications allowed: $enabled)", !enabled, rowExists(MAINTENANCE_REMINDER_HINT_TEST_TAG))
    }

    @Test
    fun withTheSwitchOffThereIsNoHintEvenWhenNotificationsAreBlocked() {
        launchVehicleCategory()
        assertFalse(rowExists(MAINTENANCE_REMINDER_HINT_TEST_TAG))
    }

    private fun launchRows(showHint: Boolean, onOpenAppSettings: () -> Unit = {}) {
        composeRule.setContent {
            MaterialTheme(typography = AppTypography) {
                val navController = rememberNavController()
                LazyColumn(Modifier.testTag(SETTINGS_LIST_TEST_TAG)) {
                    settingsRowItems(
                        vehicleRows(
                            navController = navController,
                            fuel = FuelSettingsUi(0, null, 0, 0),
                            onFuelRangeChange = {}, onFuelCapacityChange = {}, onFuelReserveChange = {},
                            remindersEnabled = true,
                            showReminderHint = showHint,
                            onRemindersChange = {},
                            onOpenAppSettings = onOpenAppSettings,
                        ),
                        highlightedRowId = null,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun theHintRowHasATextAndAButtonToTheAppSettings() {
        var opened = 0
        launchRows(showHint = true, onOpenAppSettings = { opened++ })

        assertTrue(rowExists(MAINTENANCE_REMINDER_HINT_TEST_TAG))
        composeRule.onNodeWithTag(MAINTENANCE_REMINDER_HINT_TEST_TAG).assertIsDisplayed()
        composeRule.onNode(hasText(composeRule.activity.getString(R.string.settings_maintenance_reminders_hint))).assertIsDisplayed()
        composeRule.onNode(hasText(composeRule.activity.getString(R.string.settings_permission_open_settings))).assertHeightIsAtLeast(56.dp).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun noHintRowWithoutTheCondition() {
        launchRows(showHint = false)
        assertFalse(rowExists(MAINTENANCE_REMINDER_HINT_TEST_TAG))
    }
}
