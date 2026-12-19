package de.adv990de.obd2.ui.settings

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.formatDateTimeSeconds
import de.adv990de.obd2.ui.theme.AppTheme
import de.adv990de.obd2.ui.theme.AppTypography
import de.adv990de.obd2.ui.theme.blueColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Die zustandslosen Bausteine der Seite „Absturzberichte“ (Liste und ein Bericht) — ohne Hilt, ohne ViewModel. */
@RunWith(AndroidJUnit4::class)
class CrashLogsContentDeviceTest {

    @get:Rule val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val at = 1_797_675_330_000L
    private val first = CrashLogRow("crash_20261219T101530000Z.txt", at, "java.lang.IllegalStateException: boom", isNew = true)
    private val second = CrashLogRow("crash_20261217T081502000Z.txt", at - 2 * 86_400_000L, "java.lang.NullPointerException", isNew = false)

    private fun string(id: Int) = context.getString(id)

    private fun themed(content: @androidx.compose.runtime.Composable () -> Unit) = composeRule.setContent {
        AppTheme(blueColorScheme, AppTypography) { content() }
    }

    @Test
    fun theListShowsDateHeadlineAndTheNewMarkerOnlyForNewRows() {
        themed { CrashLogsList(listOf(first, second), onOpen = {}, onDelete = {}) }

        composeRule.onNodeWithText("java.lang.IllegalStateException: boom").assertIsDisplayed()
        composeRule.onNodeWithText("java.lang.NullPointerException").assertIsDisplayed()
        composeRule.onNodeWithText(formatDateTimeSeconds(at)).assertIsDisplayed()
        assertEquals(1, composeRule.onAllNodes(hasText(string(R.string.crash_logs_new))).fetchSemanticsNodes().size)
    }

    @Test
    fun anEmptyListShowsTheEmptyState() {
        themed { CrashLogsList(emptyList(), onOpen = {}, onDelete = {}) }

        composeRule.onNodeWithTag(CRASH_LOGS_EMPTY_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.crash_logs_empty)).assertIsDisplayed()
    }

    @Test
    fun tappingARowOpensItAndTheTrashDeletesItWithoutOpeningIt() {
        val opened = mutableListOf<String>()
        val deleted = mutableListOf<String>()
        themed { CrashLogsList(listOf(first), onOpen = { opened += it }, onDelete = { deleted += it }) }

        composeRule.onNodeWithTag(crashLogRowTag(first.name)).performClick()
        assertEquals(listOf(first.name), opened)
        composeRule.onNodeWithTag(CRASH_LOG_DELETE_ONE_TEST_TAG).performClick()
        assertEquals(listOf(first.name), deleted)
        assertEquals("the trash does not also open the row", listOf(first.name), opened)
    }

    @Test
    fun theTrashAndTheRowAreGloveSizedTargets() {
        lateinit var density: Density
        themed {
            density = LocalDensity.current
            CrashLogsList(listOf(first), onOpen = {}, onDelete = {})
        }

        composeRule.onNodeWithTag(CRASH_LOG_DELETE_ONE_TEST_TAG).assertTouchTargetAtLeast56(density)
        composeRule.onNodeWithTag(crashLogRowTag(first.name)).assertTouchTargetAtLeast56(density)
    }

    @Test
    fun theReportShowsItsWholeTextAndTheButtonsHandItBackUnchanged() {
        val text = "OBD Dashboard crash report\napp: 1.60.0\n--- exception ---\njava.lang.IllegalStateException: boom\n    at a.B.c(B.kt:1)\n"
        val shared = mutableListOf<String>()
        val copied = mutableListOf<String>()
        val issue = mutableListOf<String>()
        themed {
            CrashLogDetail(CrashLogLoad.Ready(text), onShare = { shared += it }, onCopy = { copied += it }, onIssue = { issue += it })
        }

        composeRule.onNodeWithTag(CRASH_LOG_TEXT_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(text.trim(), substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(CRASH_LOG_SHARE_TEST_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(CRASH_LOG_COPY_TEST_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(CRASH_LOG_ISSUE_TEST_TAG).performScrollTo().performClick()
        assertEquals(listOf(text), shared)
        assertEquals(listOf(text), copied)
        assertEquals(listOf(text), issue)
        composeRule.onNodeWithText(string(R.string.crash_logs_hint)).assertExists()
    }

    @Test
    fun theReportButtonsAreGloveSizedTargets() {
        lateinit var density: Density
        themed {
            density = LocalDensity.current
            CrashLogDetail(CrashLogLoad.Ready("text"), onShare = {}, onCopy = {}, onIssue = {})
        }

        for (tag in listOf(CRASH_LOG_SHARE_TEST_TAG, CRASH_LOG_COPY_TEST_TAG, CRASH_LOG_ISSUE_TEST_TAG)) {
            composeRule.onNodeWithTag(tag).performScrollTo().assertTouchTargetAtLeast56(density)
        }
    }

    @Test
    fun aMissingReportSaysSoAndOffersNothingToShare() {
        themed { CrashLogDetail(CrashLogLoad.Missing, onShare = {}, onCopy = {}, onIssue = {}) }

        composeRule.onNodeWithTag(CRASH_LOG_MISSING_TEST_TAG).assertIsDisplayed()
        assertTrue(composeRule.onAllNodes(hasText(string(R.string.crash_logs_share))).fetchSemanticsNodes().isEmpty())
    }
}
