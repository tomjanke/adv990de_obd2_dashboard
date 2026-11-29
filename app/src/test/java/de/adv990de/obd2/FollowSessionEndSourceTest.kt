package de.adv990de.obd2

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Die Nachfahren-Sitzung ([de.adv990de.obd2.track.FollowSession]) ist ein Singleton im Speicher und lebt, solange der Prozess lebt — Android haelt ihn nach „Beenden“ oder Wegwischen oft
 * noch eine Weile. Ohne diese Verdrahtung fuehrte die neu gestartete App den alten Track weiter. Die Activity laesst sich im Test nicht starten, deshalb liest dieser Test den Quelltext
 * (wie `MapLayerWiringSourceTest`): das Ende der Activity beendet die Sitzung unter derselben Bedingung wie die OBD-Sitzung, und die Wege, die **nur** den Adapter trennen, fassen sie nicht an.
 */
class FollowSessionEndSourceTest {

    private fun source(path: String): String = File(projectRoot, "app/src/main/java/de/adv990de/obd2/$path").readText()

    private fun onDestroyBody(): String {
        val text = source("MainActivity.kt")
        val start = text.indexOf("override fun onDestroy()")
        assertTrue("MainActivity.onDestroy fehlt", start >= 0)
        val end = text.indexOf("super.onDestroy()", start)
        assertTrue(end > start)
        return text.substring(start, end)
    }

    @Test
    fun `destroying the activity ends the follow session under the same condition as the OBD session`() {
        val body = onDestroyBody()
        val condition = body.indexOf("shouldEndSessionOnDestroy(isChangingConfigurations)")
        val stop = body.indexOf("followSession.stop()")
        assertTrue("onDestroy muss die Bedingung der OBD-Sitzung pruefen", condition >= 0)
        assertTrue("onDestroy muss followSession.stop() rufen", stop >= 0)
        assertTrue("followSession.stop() muss hinter der Bedingung stehen (eine Drehung beendet nichts)", stop > condition)
        assertTrue("die Sitzung wird in derselben Bedingung beendet wie die OBD-Sitzung", body.indexOf("endSessionInBackground()") > condition)
    }

    @Test
    fun `the activity gets the follow session injected`() {
        assertTrue(source("MainActivity.kt").contains("@Inject lateinit var followSession: FollowSession"))
    }

    @Test
    fun `the exit dialog ends the follow session`() {
        val text = source("ui/ExitAppViewModel.kt")
        assertTrue(text.contains("private val followSession: FollowSession"))
        assertTrue(text.contains("followSession.stop()"))
    }

    @Test
    fun `only disconnecting the adapter does not end the follow session`() {
        // „Trennen“ in den Einstellungen und in der Benachrichtigung beendet nur die OBD-Sitzung; wer ein Nachfahren laufen hat, fuehrt es weiter.
        assertFalse(source("ui/settings/SettingsViewModel.kt").contains("FollowSession"))
        assertFalse(source("ObdForegroundService.kt").contains("FollowSession"))
        assertFalse(source("ObdServiceController.kt").contains("FollowSession"))
    }
}
