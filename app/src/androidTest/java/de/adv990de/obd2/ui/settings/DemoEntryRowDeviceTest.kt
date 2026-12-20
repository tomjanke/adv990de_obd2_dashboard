package de.adv990de.obd2.ui.settings

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Die Zeile "Demo" ([DemoEntryRow]) ohne die Seite: Zustaende, Grund, Aktionen und Touch-Ziele. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DemoEntryRowDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    // Pflichtbaustein jeder @HiltAndroidTest-Klasse hier (der Hilt-Graph wird je Klasse validiert).
    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private var started = 0
    private var ended = 0
    private var density = 1f

    private fun show(demoActive: Boolean = false, block: DemoBlock? = null) {
        composeRule.setContent {
            density = LocalDensity.current.density
            AppTheme(colorScheme = lightColorScheme()) { DemoEntryRow(demoActive, block, onStart = { started++ }, onEnd = { ended++ }) }
        }
        composeRule.waitForIdle()
    }

    private fun text(res: Int) = composeRule.activity.getString(res)

    @Test
    fun freeRow_startsTheDemo() {
        show()

        composeRule.onNodeWithTag(DEMO_ENTRY_ROW_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(DEMO_ENTRY_START_TEST_TAG).assertIsEnabled().assertTouchTargetAtLeast56(Density(density)).performClick()
        assertEquals(1, started)
        composeRule.onAllNodesWithTag(DEMO_ENTRY_REASON_TEST_TAG, useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithTag(DEMO_ENTRY_END_TEST_TAG).assertCountEquals(0)
    }

    // Der Grund ist ein Text ohne eigene Semantik in einem Material3-`ListItem`, das seine Kinder zu einem Knoten zusammenfasst: sein Test-Tag steht nur im
    // ungemergten Baum (`useUnmergedTree = true`). Im gemergten Baum fand ihn kein Finder — auch "assertCountEquals(0)" war dort immer wahr.
    private fun assertBlocked(block: DemoBlock) {
        show(block = block)

        composeRule.onNodeWithTag(DEMO_ENTRY_REASON_TEST_TAG, useUnmergedTree = true).assertTextContains(text(block.messageRes))
        composeRule.onNodeWithTag(DEMO_ENTRY_START_TEST_TAG).assertIsNotEnabled()
        assertEquals(0, started)
    }

    // Eine Komposition je Test (`setContent` geht nur einmal): ein Test je Grund.
    @Test fun blockedRow_namesAnAdapterThatIsConnected() = assertBlocked(DemoBlock.Connected)
    @Test fun blockedRow_namesAConnectionBeingEstablished() = assertBlocked(DemoBlock.Connecting)
    @Test fun blockedRow_namesAReconnect() = assertBlocked(DemoBlock.Reconnecting)

    @Test
    fun runningRow_offersToEndTheDemo() {
        show(demoActive = true)

        composeRule.onAllNodesWithTag(DEMO_ENTRY_START_TEST_TAG).assertCountEquals(0)
        composeRule.onNodeWithTag(DEMO_ENTRY_END_TEST_TAG).assertTouchTargetAtLeast56(Density(density)).performClick()
        assertEquals(1, ended)
    }
}
