package de.adv990de.obd2.ui.welcome

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Wann der Willkommensbildschirm von selbst erscheint: nur Neuinstallation, nur wenn nicht erledigt. */
class FirstRunTest {

    @Test
    fun `a fresh install that is not done shows the welcome screen`() {
        assertTrue(shouldShowWelcome(onboardingDone = false, firstInstallTime = 1_000L, lastUpdateTime = 1_000L))
    }

    @Test
    fun `a done welcome screen never shows again`() {
        assertFalse(shouldShowWelcome(onboardingDone = true, firstInstallTime = 1_000L, lastUpdateTime = 1_000L))
    }

    @Test
    fun `an update never shows it by itself, even when nothing is stored (cleared data of an updated app)`() {
        assertFalse(shouldShowWelcome(onboardingDone = false, firstInstallTime = 1_000L, lastUpdateTime = 2_000L))
        assertFalse(shouldShowWelcome(onboardingDone = false, firstInstallTime = 1_000L, lastUpdateTime = 1_001L))
    }

    @Test
    fun `a last update before the first install is not a fresh install either`() {
        assertFalse(shouldShowWelcome(onboardingDone = false, firstInstallTime = 2_000L, lastUpdateTime = 1_000L))
    }

    private fun info(times: InstallTimes?) = object : InstallInfo { override fun times() = times }

    @Test
    fun `welcomeAtStart reads the stored flag and the install times`() {
        val fresh = info(InstallTimes(5L, 5L))
        assertTrue(welcomeAtStart(flowOf(false), fresh))
        assertFalse(welcomeAtStart(flowOf(true), fresh))
        assertFalse(welcomeAtStart(flowOf(false), info(InstallTimes(5L, 6L))))
    }

    @Test
    fun `without readable install times there is no welcome screen`() {
        assertFalse(welcomeAtStart(flowOf(false), info(null)))
    }

    @Test
    fun `a flag that cannot be read counts as done - never an introduction because of a read error`() {
        val broken: Flow<Boolean> = flow { throw java.io.IOException("disk") }
        assertFalse(welcomeAtStart(broken, info(InstallTimes(5L, 5L))))
        val empty: Flow<Boolean> = flow { }
        assertFalse(welcomeAtStart(empty, info(InstallTimes(5L, 5L))))
    }

    @Test
    fun `the default of the seed is done`() {
        assertEquals(false, welcomeAtStart(flow { }, info(InstallTimes(1L, 1L))))
    }
}
