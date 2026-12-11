package de.adv990de.obd2.ui.settings

import android.content.res.Resources
import androidx.annotation.StringRes
import de.adv990de.obd2.R
import de.adv990de.obd2.data.AppPreferences

/** What the state lines need to know; the composable fills it from the existing view models. */
internal data class SettingsFacts(
    val connectedDeviceName: String?,
    val isConnecting: Boolean,
    val hasConnectionError: Boolean,
    /** The stored theme key (`AppPreferences.THEME_*`). */
    val theme: String,
    val useImperial: Boolean,
    val enabledAlarmCount: Int,
    val logOnlyDtc: Boolean,
    /** 0 or less = not set. */
    val rangeFullKm: Int,
    val versionName: String,
)

/** An argument that is itself a string resource (resolved with the text, so the pure function stays JVM-testable). */
internal sealed interface SummaryArg {
    data class Res(@param:StringRes val res: Int) : SummaryArg
}

/**
 * A state line as resource id plus arguments. An argument is a plain value (String, Int) or a [SummaryArg.Res];
 * [text] resolves it.
 */
internal data class CategorySummary(@param:StringRes val res: Int, val args: List<Any> = emptyList())

internal fun CategorySummary.text(resources: Resources): String =
    resources.getString(res, *args.map { if (it is SummaryArg.Res) resources.getString(it.res) else it }.toTypedArray())

/** The existing label of a stored theme key; an unknown key reads as the default scheme. */
@StringRes
internal fun schemeLabelRes(theme: String): Int = when (theme) {
    AppPreferences.THEME_SYSTEM -> R.string.settings_theme_system
    AppPreferences.THEME_LIGHT -> R.string.settings_theme_light
    AppPreferences.THEME_DARK -> R.string.settings_theme_dark
    AppPreferences.THEME_BLUE -> R.string.settings_theme_blue
    AppPreferences.THEME_AMBER -> R.string.settings_theme_amber
    AppPreferences.THEME_GREEN -> R.string.settings_theme_green
    else -> R.string.settings_theme_default
}

internal fun categorySummary(category: SettingsCategory, facts: SettingsFacts): CategorySummary = when (category) {
    // Precedence: error > connecting > connected (with the name) > not connected.
    SettingsCategory.Connection -> when {
        facts.hasConnectionError -> CategorySummary(R.string.settings_summary_connection_failed)
        facts.isConnecting -> CategorySummary(R.string.settings_summary_connecting)
        facts.connectedDeviceName != null ->
            CategorySummary(R.string.settings_summary_connected, listOf(facts.connectedDeviceName))
        else -> CategorySummary(R.string.settings_summary_not_connected)
    }
    SettingsCategory.Display -> CategorySummary(
        R.string.settings_summary_display,
        listOf(
            SummaryArg.Res(schemeLabelRes(facts.theme)),
            SummaryArg.Res(if (facts.useImperial) R.string.settings_imperial_units else R.string.settings_summary_units_metric),
        ),
    )
    SettingsCategory.Alarms -> CategorySummary(R.string.settings_summary_alarms, listOf(facts.enabledAlarmCount))
    SettingsCategory.Recording ->
        CategorySummary(if (facts.logOnlyDtc) R.string.settings_summary_recording_dtc_only else R.string.settings_summary_recording_all)
    SettingsCategory.Vehicle ->
        if (facts.rangeFullKm > 0) CategorySummary(R.string.settings_summary_range, listOf(facts.rangeFullKm))
        else CategorySummary(R.string.settings_summary_range_not_set)
    SettingsCategory.Info -> CategorySummary(R.string.settings_summary_version, listOf(facts.versionName))
}
