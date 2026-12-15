package de.adv990de.obd2.ui.vehicleinfo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.UiText
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Der Block "Verbindungsbericht" ([ConnectionReportSection]) auf dem Geraet: zustandslos, deshalb ohne ViewModel. Geprueft wird, was der Nutzer sieht — der Knopf je Zustand,
 * der **vollstaendige** Text, Teilen und Kopieren mit dem gelesenen Text, der Hinweis, der Fehlertext — und dass bei grosser Schrift nichts uebereinander liegt.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ConnectionReportSectionDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private val reportText = (1..30).joinToString("\n") { "  line $it: 41 0C 1A F8 [ok]" } + "\n  last line"

    private val shared = mutableListOf<String>()
    private val copied = mutableListOf<String>()
    private var created = 0
    private var cleared = 0

    private fun str(id: Int) = composeRule.activity.getString(id)

    private fun show(state: ReportState, connected: Boolean = true, fontScale: Float = 1f) {
        composeRule.setContent {
            val base = LocalDensity.current
            AppTheme(colorScheme = lightColorScheme()) {
                CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                    Column(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                        ConnectionReportSection(
                            state = state, isConnected = connected,
                            onCreate = { created++ }, onClear = { cleared++ },
                            onShare = { shared += it }, onCopy = { copied += it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun withoutAConnectionTheButtonIsOffAndTheReasonIsSaid() {
        show(ReportState.Idle, connected = false)

        composeRule.onNodeWithTag(CONNECTION_REPORT_CREATE_TEST_TAG).assertIsNotEnabled()
        composeRule.onNodeWithText(str(R.string.connection_report_not_connected)).assertIsDisplayed()
    }

    @Test
    fun idleWithAConnectionOffersTheButtonAndTapsCreate() {
        show(ReportState.Idle)

        val button = composeRule.onNodeWithTag(CONNECTION_REPORT_CREATE_TEST_TAG)
        button.assertIsEnabled().assertTouchTargetAtLeast56(composeRule.density)
        button.performClick()

        assertEquals(1, created)
        composeRule.onAllNodesWithText(str(R.string.connection_report_not_connected)).assertCountEquals(0)
    }

    @Test
    fun whileRunningTheButtonIsOffAndTheProgressIsShown() {
        show(ReportState.Running)

        composeRule.onNodeWithTag(CONNECTION_REPORT_CREATE_TEST_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(CONNECTION_REPORT_RUNNING_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.connection_report_running)).assertIsDisplayed()
    }

    @Test
    fun aReadyReportShowsTheWholeTextTheHintAndTheActions() {
        show(ReportState.Ready(reportText))

        // Der ganze Text, auch die letzte Zeile, nicht gekappt: der Nutzer liest ihn vor dem Weitergeben.
        composeRule.onNodeWithTag(CONNECTION_REPORT_TEXT_TEST_TAG).assertTextEquals(reportText)
        composeRule.onNodeWithTag(CONNECTION_REPORT_TEXT_TEST_TAG).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.connection_report_hint)).performScrollTo().assertIsDisplayed()
        for (tag in listOf(CONNECTION_REPORT_SHARE_TEST_TAG, CONNECTION_REPORT_COPY_TEST_TAG, CONNECTION_REPORT_CLEAR_TEST_TAG)) {
            composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().assertTouchTargetAtLeast56(composeRule.density)
        }
    }

    @Test
    fun shareCopyAndDiscardPassTheShownText() {
        show(ReportState.Ready(reportText))

        composeRule.onNodeWithTag(CONNECTION_REPORT_SHARE_TEST_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(CONNECTION_REPORT_COPY_TEST_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(CONNECTION_REPORT_CLEAR_TEST_TAG).performScrollTo().performClick()

        assertEquals(listOf(reportText), shared)
        assertEquals(listOf(reportText), copied)
        assertEquals(1, cleared)
    }

    @Test
    fun aFailedReportShowsTheErrorAndOffersANewTry() {
        show(ReportState.Failed(UiText.StringResource(R.string.obd_err_connection_lost)))

        composeRule
            .onNodeWithText(str(R.string.connection_report_error_prefix).replace("%1\$s", str(R.string.obd_err_connection_lost)))
            .assertIsDisplayed()
        composeRule.onNodeWithTag(CONNECTION_REPORT_CREATE_TEST_TAG).assertIsEnabled()
    }

    @Test
    fun withALargeFontTheButtonsStayReadableAndDoNotOverlap() {
        show(ReportState.Ready(reportText), fontScale = 1.3f)

        val share = composeRule.onNodeWithTag(CONNECTION_REPORT_SHARE_TEST_TAG).performScrollTo().fetchSemanticsNode().boundsInRoot
        val copy = composeRule.onNodeWithTag(CONNECTION_REPORT_COPY_TEST_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue("Teilen und Kopieren liegen nebeneinander, ohne sich zu ueberdecken: $share / $copy", share.right <= copy.left + 1f)
        composeRule.onNodeWithTag(CONNECTION_REPORT_SHARE_TEST_TAG).assertTouchTargetAtLeast56(composeRule.density)
    }
}
