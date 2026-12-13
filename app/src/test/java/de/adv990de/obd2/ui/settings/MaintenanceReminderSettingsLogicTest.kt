package de.adv990de.obd2.ui.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Wann die Zeile der Wartungserinnerung auf gesperrte Benachrichtigungen hinweist: nur, wenn der Schalter an ist (sonst gibt es nichts zu melden und der Hinweis wäre Lärm). */
class MaintenanceReminderSettingsLogicTest {

    @Test
    fun `the hint shows when the switch is on and notifications are off`() {
        assertTrue(maintenanceReminderHint(enabled = true, notificationsEnabled = false))
    }

    @Test
    fun `no hint when notifications are allowed`() {
        assertFalse(maintenanceReminderHint(enabled = true, notificationsEnabled = true))
    }

    @Test
    fun `no hint while the switch is off`() {
        assertFalse(maintenanceReminderHint(enabled = false, notificationsEnabled = false))
        assertFalse(maintenanceReminderHint(enabled = false, notificationsEnabled = true))
    }
}
