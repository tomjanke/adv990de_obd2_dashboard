package de.adv990de.obd2.ui.settings

import de.adv990de.obd2.R
import de.adv990de.obd2.data.AppPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

/** The state line under each settings category: what the user sees without opening it. Pure, so no device is needed. */
class SettingsCategorySummaryTest {

    private val base = SettingsFacts(
        connectedDeviceName = null,
        isConnecting = false,
        hasConnectionError = false,
        theme = AppPreferences.THEME_BLUE,
        useImperial = false,
        enabledAlarmCount = 3,
        logOnlyDtc = false,
        rangeFullKm = 0,
        versionName = "1.54.1",
    )

    private fun summary(category: SettingsCategory, facts: SettingsFacts = base) = categorySummary(category, facts)

    @Test
    fun connectionSummary_namesTheDevice_orSaysNotConnected_orConnecting_orFailed() {
        val conn = SettingsCategory.Connection
        assertEquals(CategorySummary(R.string.settings_summary_not_connected), summary(conn))
        assertEquals(
            CategorySummary(R.string.settings_summary_connected, listOf("MWT_OBD2")),
            summary(conn, base.copy(connectedDeviceName = "MWT_OBD2")),
        )
        assertEquals(
            CategorySummary(R.string.settings_summary_connecting),
            summary(conn, base.copy(connectedDeviceName = "MWT_OBD2", isConnecting = true)),
        )
        // Precedence: error beats connecting beats connected beats not connected.
        assertEquals(
            CategorySummary(R.string.settings_summary_connection_failed),
            summary(conn, base.copy(connectedDeviceName = "MWT_OBD2", isConnecting = true, hasConnectionError = true)),
        )
        assertEquals(CategorySummary(R.string.settings_summary_connecting), summary(conn, base.copy(isConnecting = true)))
    }

    @Test
    fun displaySummary_combinesTheSchemeAndTheUnits() {
        val display = SettingsCategory.Display
        assertEquals(
            CategorySummary(
                R.string.settings_summary_display,
                listOf(SummaryArg.Res(R.string.settings_theme_blue), SummaryArg.Res(R.string.settings_summary_units_metric)),
            ),
            summary(display),
        )
        assertEquals(
            CategorySummary(
                R.string.settings_summary_display,
                listOf(SummaryArg.Res(R.string.settings_theme_amber), SummaryArg.Res(R.string.settings_imperial_units)),
            ),
            summary(display, base.copy(theme = AppPreferences.THEME_AMBER, useImperial = true)),
        )
        assertEquals(R.string.settings_theme_green, schemeLabelRes(AppPreferences.THEME_GREEN))
        assertEquals(R.string.settings_theme_system, schemeLabelRes(AppPreferences.THEME_SYSTEM))
        assertEquals(R.string.settings_theme_light, schemeLabelRes(AppPreferences.THEME_LIGHT))
        assertEquals(R.string.settings_theme_dark, schemeLabelRes(AppPreferences.THEME_DARK))
        // An unknown stored key falls back to the default scheme label, never to nothing.
        assertEquals(R.string.settings_theme_default, schemeLabelRes("something-new"))
    }

    @Test
    fun alarmSummary_countsTheEnabledAlarms_0To3() {
        for (count in 0..3) {
            assertEquals(
                CategorySummary(R.string.settings_summary_alarms, listOf(count)),
                summary(SettingsCategory.Alarms, base.copy(enabledAlarmCount = count)),
            )
        }
    }

    @Test
    fun recordingSummary_followsTheSwitch() {
        assertEquals(CategorySummary(R.string.settings_summary_recording_all), summary(SettingsCategory.Recording))
        assertEquals(
            CategorySummary(R.string.settings_summary_recording_dtc_only),
            summary(SettingsCategory.Recording, base.copy(logOnlyDtc = true)),
        )
    }

    @Test
    fun vehicleSummary_showsTheRange_orNotSet() {
        val vehicle = SettingsCategory.Vehicle
        assertEquals(CategorySummary(R.string.settings_summary_range, listOf(280)), summary(vehicle, base.copy(rangeFullKm = 280)))
        assertEquals(CategorySummary(R.string.settings_summary_range_not_set), summary(vehicle, base.copy(rangeFullKm = 0)))
        assertEquals(CategorySummary(R.string.settings_summary_range_not_set), summary(vehicle, base.copy(rangeFullKm = -5)))
    }

    @Test
    fun infoSummary_showsTheVersion() {
        assertEquals(
            CategorySummary(R.string.settings_summary_version, listOf("1.54.1")),
            summary(SettingsCategory.Info),
        )
    }
}
