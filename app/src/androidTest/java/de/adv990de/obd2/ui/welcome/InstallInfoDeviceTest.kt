package de.adv990de.obd2.ui.welcome

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Die echte Naht zu `PackageInfo`: die Zeiten sind lesbar und plausibel (die Entscheidung selbst ist `FirstRunTest`). */
@RunWith(AndroidJUnit4::class)
class InstallInfoDeviceTest {

    @Test
    fun theInstallTimesOfThisAppAreReadable() {
        val times = AndroidInstallInfo(ApplicationProvider.getApplicationContext()).times()
        assertNotNull(times)
        assertTrue("installed after 2020", times!!.firstInstallTime > 1_577_836_800_000L)
        assertTrue("an update never lies before the first install", times.lastUpdateTime >= times.firstInstallTime)
    }
}
