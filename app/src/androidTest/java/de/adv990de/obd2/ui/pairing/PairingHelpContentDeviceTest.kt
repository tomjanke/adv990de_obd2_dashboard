package de.adv990de.obd2.ui.pairing

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.permission.BLUETOOTH_PROMPT_GRANT_TEST_TAG
import de.adv990de.obd2.ui.permission.BLUETOOTH_PROMPT_SETTINGS_TEST_TAG
import de.adv990de.obd2.ui.permission.BluetoothPermissionState
import de.adv990de.obd2.ui.theme.AppTheme
import de.adv990de.obd2.ui.theme.AppTypography
import de.adv990de.obd2.ui.theme.blueColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Die Koppelhilfe ohne Hilt und ohne Navigation: fuenf nummerierte Schritte, der Berechtigungsknopf nur ohne Berechtigung, der Knopf in die Bluetooth-Einstellungen (56 dp),
 * die ehrlichen Grenzen im Text, und der Weg ohne Einstellungs-Handler (kein Absturz). Der Weg durch die Systemeinstellungen selbst ist nicht bedienbar (sie liegen ausserhalb der Test-App).
 */
@RunWith(AndroidJUnit4::class)
class PairingHelpContentDeviceTest {

    @get:Rule val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val density = Density(context)
    private fun string(id: Int) = context.getString(id)

    private fun show(
        permission: BluetoothPermissionState = BluetoothPermissionState { false },
        onOpenBluetoothSettings: () -> Unit = {},
        onGrant: () -> Unit = {},
        onBack: () -> Unit = {},
        onOpenAppSettings: () -> Unit = {},
        openFailed: Boolean = false,
    ) = composeRule.setContent {
        AppTheme(blueColorScheme, AppTypography) {
            PairingHelpContent(permission, onOpenBluetoothSettings, onGrant, onBack, onOpenAppSettings = onOpenAppSettings, openFailed = openFailed)
        }
    }

    private fun scrollTo(tag: String) = composeRule.onNodeWithTag(tag).performScrollTo()

    @Test
    fun fiveNumberedStepsAreOnThePage_eachWithItsTitle() {
        show()

        val titles = listOf(
            R.string.pairing_step_1_title, R.string.pairing_step_2_title, R.string.pairing_step_3_title,
            R.string.pairing_step_4_title, R.string.pairing_step_5_title,
        )
        for ((index, title) in titles.withIndex()) {
            val number = index + 1
            scrollTo(pairingStepTestTag(number)).assertIsDisplayed()
            composeRule.onNodeWithTag(pairingStepNumberTestTag(number), useUnmergedTree = true).assertTextEquals(number.toString())
            composeRule.onNodeWithText(string(title)).assertExists()
        }
        composeRule.onAllNodesWithTag(pairingStepTestTag(6)).assertCountEquals(0)
    }

    @Test
    fun theBluetoothSettingsButton_isAtLeast56dp_andOpensTheSettings() {
        var opened = 0
        show(onOpenBluetoothSettings = { opened++ })

        scrollTo(PAIRING_HELP_BT_SETTINGS_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(PAIRING_HELP_BT_SETTINGS_TEST_TAG).assertTouchTargetAtLeast56(density).performClick()

        assertEquals(1, opened)
        composeRule.onNodeWithText(string(R.string.pairing_open_bluetooth_settings)).assertExists()
    }

    @Test
    fun theGrantButton_isThereWhileThePermissionIsMissing_andGoneOnceItIsGranted() {
        var granted = false
        val state = BluetoothPermissionState { granted }
        var grants = 0
        show(permission = state, onGrant = { grants++ })

        scrollTo(BLUETOOTH_PROMPT_GRANT_TEST_TAG).assertIsDisplayed().assertTouchTargetAtLeast56(density).performClick()
        assertEquals(1, grants)

        granted = true
        composeRule.runOnIdle { state.refresh() }

        composeRule.onAllNodesWithTag(BLUETOOTH_PROMPT_GRANT_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun withTheBluetoothPermissionAlreadyGranted_thereIsNoGrantButtonAtAll() {
        show(permission = BluetoothPermissionState { true })

        composeRule.onAllNodesWithTag(BLUETOOTH_PROMPT_GRANT_TEST_TAG).assertCountEquals(0)
        composeRule.onAllNodesWithTag(BLUETOOTH_PROMPT_SETTINGS_TEST_TAG).assertCountEquals(0)
        // Die Schritte stehen trotzdem alle da (Schritt 3 erklaert nur, wofuer die Berechtigung dient).
        scrollTo(pairingStepTestTag(3)).assertIsDisplayed()
    }

    @Test
    fun afterADenial_theWayIntoTheAppSettingsIsOffered_andLeadsThere() {
        val state = BluetoothPermissionState { false }.also { it.onRequestResult() }
        var settings = 0
        show(permission = state, onOpenAppSettings = { settings++ })

        scrollTo(BLUETOOTH_PROMPT_SETTINGS_TEST_TAG).assertTouchTargetAtLeast56(density).performClick()

        assertEquals(1, settings)
    }

    @Test
    fun theLimitsAreInTheText() {
        show()

        scrollTo(PAIRING_HELP_LIMITS_TEST_TAG).assertIsDisplayed()
        for (res in listOf(
            R.string.pairing_limit_classic, R.string.pairing_limit_standard, R.string.pairing_limit_tested, R.string.pairing_limit_report,
        )) {
            composeRule.onNodeWithText("• " + string(res)).assertExists()
        }
    }

    @Test
    fun aFailedOpen_isSaid_andOtherwiseNothingIsSaid() {
        show(openFailed = true)
        scrollTo(PAIRING_HELP_OPEN_FAILED_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.pairing_open_failed)).assertExists()
    }

    @Test
    fun withoutAFailure_theFailureTextIsNotThere() {
        show(openFailed = false)
        composeRule.onAllNodesWithTag(PAIRING_HELP_OPEN_FAILED_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun theBackArrowLeaves() {
        var back = 0
        show(onBack = { back++ })

        composeRule.onNodeWithContentDescription(string(R.string.nav_back_desc)).performClick()

        assertEquals(1, back)
    }

    // ── die Intents (echte Android-Klassen) ──────────────────────────────────

    @Test
    fun bluetoothSettingsIntent_carriesTheBluetoothSettingsAction() {
        assertEquals(Settings.ACTION_BLUETOOTH_SETTINGS, bluetoothSettingsIntent().action)
    }

    /** Ein Kontext, bei dem keine Aktivitaet startet — wie ein Geraet ohne Einstellungs-Handler. */
    private class NoHandlerContext(base: Context) : ContextWrapper(base) {
        val tried = mutableListOf<String?>()
        override fun startActivity(intent: Intent) {
            tried += intent.action
            throw ActivityNotFoundException()
        }
    }

    @Test
    fun withoutAnySettingsHandler_openingFails_softly_andTriedBothIntents() {
        val ctx = NoHandlerContext(context)

        val opened = ctx.openBluetoothSettings()

        assertFalse("nichts zu starten heisst false, kein Absturz", opened)
        assertEquals(listOf(Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_SETTINGS), ctx.tried)
    }

    @Test
    fun withoutABluetoothHandlerButWithGeneralSettings_theGeneralSettingsOpen() {
        val started = mutableListOf<String?>()
        val ctx = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                started += intent.action
                if (intent.action == Settings.ACTION_BLUETOOTH_SETTINGS) throw ActivityNotFoundException()
            }
        }

        assertTrue(ctx.openBluetoothSettings())
        assertEquals(listOf(Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_SETTINGS), started)
    }
}
