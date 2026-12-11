package de.adv990de.obd2.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Geraete-Test des gemeinsamen [SectionSwitch]: Segmenthoehe, Auswahlzustand, Rueckruf und die Tags des Aufrufers. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SectionSwitchTest {

    private enum class Option { Alpha, Beta, Gamma }

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue
    @JvmField
    val obdRepository: ObdRepository = idleObdRepository()

    @Before
    fun setup() {
        hiltRule.inject()
    }

    private fun tag(option: Option) = "test_switch_${option.name}"

    private fun show(selected: Option, onSelect: (Option) -> Unit = {}) {
        composeRule.setContent {
            MaterialTheme {
                SectionSwitch(
                    options = Option.entries,
                    selected = selected,
                    label = { it.name },
                    testTag = ::tag,
                    onSelect = onSelect,
                )
            }
        }
    }

    @Test
    fun itShowsOneSegmentPerOption_eachAtLeast56dp() {
        show(Option.Alpha)
        for (option in Option.entries) {
            composeRule.onNodeWithTag(tag(option)).assertHeightIsAtLeast(56.dp)
        }
    }

    @Test
    fun theSelectedOptionIsMarkedSelected() {
        show(Option.Beta)
        composeRule.onNodeWithTag(tag(Option.Beta)).assertIsSelected()
        composeRule.onNodeWithTag(tag(Option.Alpha)).assertIsNotSelected()
        composeRule.onNodeWithTag(tag(Option.Gamma)).assertIsNotSelected()
    }

    @Test
    fun tappingASegmentReportsItsOption() {
        val reported = mutableListOf<Option>()
        show(Option.Alpha) { reported += it }
        composeRule.onNodeWithTag(tag(Option.Gamma)).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(Option.Gamma), reported)
    }

    @Test
    fun theTagsComeFromTheCaller() {
        show(Option.Alpha)
        for (option in Option.entries) {
            composeRule.onNodeWithTag("test_switch_${option.name}").assertExists()
        }
    }
}
