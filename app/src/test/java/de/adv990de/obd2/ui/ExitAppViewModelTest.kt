package de.adv990de.obd2.ui

import android.content.Context
import de.adv990de.obd2.ObdServiceController
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.track.FollowSession
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * exitApp() is a plain suspend fun (no internal viewModelScope.launch), unlike
 * SettingsViewModel.disconnect() which it otherwise mirrors exactly: BottomNav needs to await it
 * before calling Activity.finishAffinity(), so the caller must own the coroutine.
 */
class ExitAppViewModelTest {

    private fun makeVm(
        obdRepo: ObdRepository = mockk { every { isDemo } returns false; coEvery { disconnectByUser() } just Runs },
        appContext: Context = mockk(relaxed = true),
        followSession: FollowSession = mockk(relaxed = true),
    ) = ExitAppViewModel(
        ObdServiceController(
            obdRepo, mockk(relaxed = true), appContext, mockk(relaxed = true),
            CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
        ),
        followSession,
    )

    @Test
    fun `exitApp disconnects as a USER disconnect, so no reconnect fights the shutdown`() = runTest {
        val obdRepo = mockk<ObdRepository> { every { isDemo } returns false; coEvery { disconnectByUser() } just Runs }
        val vm = makeVm(obdRepo = obdRepo)

        vm.exitApp()

        coVerify { obdRepo.disconnectByUser() }
    }

    @Test
    fun `exitApp never throws when the disconnect fails - the app still has to close (UID-20)`() = runTest {
        // BottomNav ruft nach exitApp() finishAffinity(). Eine Ausnahme aus der Trennung beendete in der Komposition-Coroutine
        // den Prozess und liess das Beenden unvollendet.
        val obdRepo = mockk<ObdRepository> { every { isDemo } returns false; coEvery { disconnectByUser() } throws IllegalStateException("boom") }
        val ctx = mockk<Context>(relaxed = true)
        val vm = makeVm(obdRepo = obdRepo, appContext = ctx)

        vm.exitApp()    // darf nicht werfen

        verify { ctx.stopService(any()) }
    }

    @Test
    fun `exitApp stops the foreground service`() = runTest {
        val ctx = mockk<Context>(relaxed = true)
        val vm = makeVm(appContext = ctx)

        vm.exitApp()

        verify { ctx.stopService(any()) }
    }

    @Test
    fun `exitApp ends the follow session too - a restarted app must not keep following the old track`() = runTest {
        val follow = mockk<FollowSession>(relaxed = true)
        val vm = makeVm(followSession = follow)

        vm.exitApp()

        verify(exactly = 1) { follow.stop() }
    }

    @Test
    fun `exitApp ends the follow session even when the disconnect fails`() = runTest {
        val obdRepo = mockk<ObdRepository> { every { isDemo } returns false; coEvery { disconnectByUser() } throws IllegalStateException("boom") }
        val follow = mockk<FollowSession>(relaxed = true)
        val vm = makeVm(obdRepo = obdRepo, followSession = follow)

        vm.exitApp()

        verify(exactly = 1) { follow.stop() }
    }
}
