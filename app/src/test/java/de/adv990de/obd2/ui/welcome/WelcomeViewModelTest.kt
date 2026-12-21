package de.adv990de.obd2.ui.welcome

import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {

    private val prefs = mockk<AppPreferences>(relaxed = true)
    private val log = mockk<AppLogRepository>(relaxed = true)
    private fun vm(scope: TestScope) = WelcomeViewModel(prefs, log, scope)

    @Test
    fun `every way and skip set onboarding_done`() = runTest(UnconfinedTestDispatcher()) {
        for (choice in WelcomeChoice.entries) {
            val v = vm(this)
            v.finish(choice)
        }
        coVerify(exactly = WelcomeChoice.entries.size) { prefs.setOnboardingDone(true) }
    }

    @Test
    fun `the targets of the ways`() {
        assertEquals(WelcomeTarget.PairingHelp, welcomeTargetFor(WelcomeChoice.Adapter))
        assertEquals(WelcomeTarget.Dashboard, welcomeTargetFor(WelcomeChoice.Demo))
        assertEquals(WelcomeTarget.Logbook, welcomeTargetFor(WelcomeChoice.LogbookOnly))
        assertEquals(WelcomeTarget.Stay, welcomeTargetFor(WelcomeChoice.Skip))
    }

    @Test
    fun `finish returns the target of the choice`() = runTest(UnconfinedTestDispatcher()) {
        val v = vm(this)
        assertEquals(WelcomeTarget.PairingHelp, v.finish(WelcomeChoice.Adapter))
        assertEquals(WelcomeTarget.Dashboard, v.finish(WelcomeChoice.Demo))
        assertEquals(WelcomeTarget.Logbook, v.finish(WelcomeChoice.LogbookOnly))
        assertEquals(WelcomeTarget.Stay, v.finish(WelcomeChoice.Skip))
    }

    @Test
    fun `a failing write never blocks the way and ends in the app log`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { prefs.setOnboardingDone(true) } throws java.io.IOException("disk full")
        val v = vm(this)
        assertEquals(WelcomeTarget.Dashboard, v.finish(WelcomeChoice.Demo))
        coVerify { log.log(LogLevel.WARN, match { it.contains("disk full") }) }
    }

    @Test
    fun `the write lives in the application scope - it survives the view model`() = runTest(UnconfinedTestDispatcher()) {
        // Eine Seite, die gleich nach der Wahl verlassen wird, darf das Schreiben nicht mitnehmen: es laeuft im uebergebenen (Anwendungs-)Scope, nicht im viewModelScope.
        val v = WelcomeViewModel(prefs, log, this)
        v.finish(WelcomeChoice.Skip)
        coVerify { prefs.setOnboardingDone(true) }
    }

    @Test
    fun `waiting for the demo ends as soon as it runs`() = runTest {
        val active = MutableStateFlow(false)
        var result: Boolean? = null
        val job = launch { result = awaitDemoStarted(active, timeoutMs = 5_000) }
        advanceTimeBy(1_000)
        assertEquals(null, result)
        active.value = true
        job.join()
        assertTrue(result == true)
    }

    @Test
    fun `waiting for the demo gives up after the timeout - the way continues anyway`() = runTest {
        val active = MutableStateFlow(false)
        assertFalse(awaitDemoStarted(active, timeoutMs = 5_000))
    }

    @Test
    fun `a demo that already runs is no wait`() = runTest {
        assertTrue(awaitDemoStarted(MutableStateFlow(true), timeoutMs = 5_000))
    }
}
