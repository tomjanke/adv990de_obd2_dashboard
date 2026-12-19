package de.adv990de.obd2.ui.settings

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.compose.ui.test.waitUntilDoesNotExist
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.crash.CrashLogHeader
import de.adv990de.obd2.crash.CrashLogStore
import de.adv990de.obd2.crash.formatCrashLog
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.ShortcutNavHost
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/** Die Seite „Absturzberichte“ mit dem echten ViewModel und dem echten Speicher (Dateien im privaten Ordner der Debug-App). Teilen und Browser sind nicht bedienbar (Systemfenster). */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class CrashLogsScreenDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Inject lateinit var store: CrashLogStore

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun string(id: Int) = composeRule.activity.getString(id)

    @Before fun setup() {
        hiltRule.inject()
        store.deleteAll()
    }

    @After fun tearDown() = store.deleteAll()

    private fun seed(message: String, atMillis: Long = System.currentTimeMillis()): String {
        val header = CrashLogHeader("1.60.0", 37, "Test Phone", atMillis, 5, "main")
        return store.write(formatCrashLog(header, IllegalStateException(message)), atMillis)!!
    }

    private fun show() {
        composeRule.setContent {
            val controller = rememberNavController()
            ShortcutNavHost(controller) { CrashLogsScreen(navController = it) }
        }
    }

    @Test
    fun theSeededReportsAreListedNewestFirstAndMarkedNew() {
        seed("older", System.currentTimeMillis() - 60_000)
        seed("newer")
        show()

        composeRule.waitUntilExactlyOneExists(hasText("java.lang.IllegalStateException: newer"), 5_000)
        composeRule.onNodeWithText("java.lang.IllegalStateException: older").assertIsDisplayed()
        assertEquals(2, composeRule.onAllNodesWithTextCount(string(R.string.crash_logs_new)))
    }

    @Test
    fun noReportsShowTheEmptyStateAndTheClearAllButtonIsOff() {
        show()

        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.crash_logs_empty)), 5_000)
        composeRule.onNodeWithTag(CRASH_LOGS_CLEAR_ALL_TEST_TAG).assertIsNotEnabled()
    }

    @Test
    fun openingAReportShowsItsTextAndBackClosesTheReportBeforeThePage() {
        seed("boom")
        show()
        composeRule.waitUntilExactlyOneExists(hasText("java.lang.IllegalStateException: boom"), 5_000)

        composeRule.onNodeWithText("java.lang.IllegalStateException: boom").performClick()
        composeRule.waitUntilExactlyOneExists(androidx.compose.ui.test.hasTestTag(CRASH_LOG_TEXT_TEST_TAG), 5_000)
        composeRule.onNodeWithText("OBD Dashboard crash report", substring = true).assertIsDisplayed()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("java.lang.IllegalStateException: boom").assertIsDisplayed() // back on the list, not off the page
    }

    @Test
    fun copyPutsTheShownTextOnTheClipboardAndSaysSo() {
        seed("boom")
        show()
        composeRule.waitUntilExactlyOneExists(hasText("java.lang.IllegalStateException: boom"), 5_000)
        composeRule.onNodeWithText("java.lang.IllegalStateException: boom").performClick()
        composeRule.waitUntilExactlyOneExists(androidx.compose.ui.test.hasTestTag(CRASH_LOG_TEXT_TEST_TAG), 5_000)

        composeRule.onNodeWithTag(CRASH_LOG_COPY_TEST_TAG).performScrollTo().performClick()

        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.crash_logs_copied)), 5_000)
        val clip = InstrumentationRegistry.getInstrumentation().targetContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = clip.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue(copied, copied.contains("java.lang.IllegalStateException: boom"))
        assertTrue(copied, copied.contains("--- app log"))
    }

    @Test
    fun deletingARowHidesItAtOnceAndUndoBringsItBack() {
        val name = seed("boom")
        show()
        composeRule.waitUntilExactlyOneExists(hasText("java.lang.IllegalStateException: boom"), 5_000)

        composeRule.onNodeWithTag(CRASH_LOG_DELETE_ONE_TEST_TAG).performClick()
        composeRule.waitUntilDoesNotExist(hasText("java.lang.IllegalStateException: boom"), 5_000)
        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.crash_logs_deleted)), 5_000)
        assertTrue("the file is still there during the undo window", store.read(name) != null)

        composeRule.onNodeWithText(string(R.string.undo)).performClick()
        composeRule.waitUntilExactlyOneExists(hasText("java.lang.IllegalStateException: boom"), 5_000)
        assertTrue(store.read(name) != null)
    }

    @Test
    fun clearAllAsksFirstAndCancelKeepsEverything() {
        seed("one")
        seed("two", System.currentTimeMillis() - 1000)
        show()
        composeRule.waitUntilExactlyOneExists(hasText("java.lang.IllegalStateException: one"), 5_000)

        composeRule.onNodeWithTag(CRASH_LOGS_CLEAR_ALL_TEST_TAG).assertIsEnabled().performClick()
        composeRule.onNodeWithText(string(R.string.crash_logs_clear_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.cancel)).performClick()

        composeRule.onNodeWithText("java.lang.IllegalStateException: one").assertIsDisplayed()
        assertEquals(2, store.list().size)
    }

    @Test
    fun clearAllHidesEveryRowAndOffersUndo() {
        seed("one")
        seed("two", System.currentTimeMillis() - 1000)
        show()
        composeRule.waitUntilExactlyOneExists(hasText("java.lang.IllegalStateException: one"), 5_000)

        composeRule.onNodeWithTag(CRASH_LOGS_CLEAR_ALL_TEST_TAG).performClick()
        composeRule.onNodeWithText(string(R.string.delete)).performClick()

        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.crash_logs_empty)), 5_000)
        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.crash_logs_deleted)), 5_000)
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTextCount(text: String): Int =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size
}
