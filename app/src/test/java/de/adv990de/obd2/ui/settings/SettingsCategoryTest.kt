package de.adv990de.obd2.ui.settings

import de.adv990de.obd2.R
import org.junit.Assert.assertEquals
import org.junit.Test

/** The six categories of the settings page: their order and titles are the order and headings of the old flat page. */
class SettingsCategoryTest {

    @Test
    fun theSixCategoriesKeepTheOrderAndTheirTitleStrings() {
        assertEquals(
            listOf(
                SettingsCategory.Connection to R.string.settings_connection_section,
                SettingsCategory.Display to R.string.settings_display_section,
                SettingsCategory.Alarms to R.string.settings_alarms_section,
                SettingsCategory.Recording to R.string.settings_recording_section,
                SettingsCategory.Vehicle to R.string.settings_group_vehicle,
                SettingsCategory.Info to R.string.settings_group_info,
            ),
            SettingsCategory.entries.map { it to it.titleRes },
        )
    }

    @Test
    fun everyCategoryHasAUniqueTestTag() {
        val tags = SettingsCategory.entries.map { it.testTag }
        assertEquals(tags.size, tags.toSet().size)
        assertEquals(true, tags.all { it.isNotBlank() })
    }
}
