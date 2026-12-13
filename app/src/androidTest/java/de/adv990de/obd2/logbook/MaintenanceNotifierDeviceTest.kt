package de.adv990de.obd2.logbook

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.service.notification.StatusBarNotification
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.logbook.formatLogDate
import de.adv990de.obd2.ui.logbook.formatOdometer
import de.adv990de.obd2.ui.logbook.labelRes
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Die echte Systembenachrichtigung der Wartungserinnerung ([AndroidMaintenanceNotifier]) am Gerät: Kanal, Id, Titel, Text, Abräumen. Der Zweig „Benachrichtigungen gesperrt“ steht nicht hier — die
 * Berechtigung zur Laufzeit zu entziehen beendet den Testprozess; die Entscheidung dazu prüft der Lauf (`MaintenanceReminderRunnerTest`).
 */
@RunWith(AndroidJUnit4::class)
class MaintenanceNotifierDeviceTest {

    // Ab Android 13 verwirft das System jede Benachrichtigung ohne diese Berechtigung. Sie wird erteilt, nie entzogen.
    @get:Rule
    val permissionRule: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val manager: NotificationManager get() = ctx.getSystemService(NotificationManager::class.java)
    private lateinit var notifier: AndroidMaintenanceNotifier
    private val ids = MAINTENANCE_TYPES.map(::maintenanceNotificationId)

    @Before
    fun setUp() {
        createMaintenanceNotificationChannel(ctx)
        ids.forEach { manager.cancel(it) }
        val deadline = System.currentTimeMillis() + 5_000
        while (!manager.areNotificationsEnabled() && System.currentTimeMillis() < deadline) Thread.sleep(50)
        assertTrue("notifications are not allowed for the test app", manager.areNotificationsEnabled())
        notifier = AndroidMaintenanceNotifier(ctx)
    }

    @After
    fun tearDown() {
        ids.forEach { manager.cancel(it) }
    }

    private fun active(id: Int): StatusBarNotification? = manager.activeNotifications.firstOrNull { it.id == id && it.packageName == ctx.packageName }

    private fun awaitActive(id: Int): Notification {
        val deadline = System.currentTimeMillis() + 5_000
        while (active(id) == null && System.currentTimeMillis() < deadline) Thread.sleep(50)
        assertNotNull("no notification with id $id (allowed=${manager.areNotificationsEnabled()})", active(id))
        return active(id)!!.notification
    }

    private fun title(n: Notification) = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()

    private fun text(n: Notification) = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    private fun row(type: LogType, km: Pair<Int, DueState>? = null, time: Triple<LocalDate, Int, DueState>? = null) = MaintenanceRow(
        item = MaintenanceItem(type, logEntry(type), null, null, null, 1, LocalDate.of(2026, 1, 1)),
        intervalKm = km?.let { 6000 },
        due = km?.let { MaintenanceDue.Planned(it.first, it.second) } ?: MaintenanceDue.NotSet,
        kmSince = null,
        intervalMonths = time?.let { 12 },
        timeDue = time?.let { TimeDue.Planned(it.first, it.second, it.third) } ?: TimeDue.NotSet,
    )

    private fun logEntry(type: LogType) = LogEntry(1, type, LocalDate.of(2026, 1, 1), 1_000, null, null, null, null, if (type.hasBrand) "Muster Tour" else null)

    @Test
    fun theChannelIsCreatedWithDefaultImportance() {
        val channel = manager.getNotificationChannel(MAINTENANCE_CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
    }

    @Test
    fun anOverdueKindPostsUnderItsIdWithTheKindInTheTitleAndTheReasonInTheText() {
        val posted = notifier.show(row(LogType.CHAIN_SMALL, km = -40 to DueState.Overdue))
        assertTrue(posted)

        val n = awaitActive(maintenanceNotificationId(LogType.CHAIN_SMALL))
        assertEquals(MAINTENANCE_CHANNEL_ID, n.channelId)
        assertEquals(ctx.getString(R.string.notif_maintenance_title_overdue, ctx.getString(LogType.CHAIN_SMALL.labelRes())), title(n))
        assertTrue("text names the km: ${text(n)}", text(n)!!.contains("40"))
    }

    @Test
    fun aSoonKindUsesTheSoonTitle() {
        notifier.show(row(LogType.TIRE_CHANGE, km = 80 to DueState.Soon))
        val n = awaitActive(maintenanceNotificationId(LogType.TIRE_CHANGE))
        assertEquals(ctx.getString(R.string.notif_maintenance_title_soon, ctx.getString(LogType.TIRE_CHANGE.labelRes())), title(n))
    }

    @Test
    fun bothReasonsStandInTheText() {
        notifier.show(row(LogType.SERVICE_SMALL, km = -10 to DueState.Overdue, time = Triple(LocalDate.of(2026, 12, 1), -12, DueState.Overdue)))
        val n = awaitActive(maintenanceNotificationId(LogType.SERVICE_SMALL))
        assertTrue(text(n)!!.contains(" · "))
    }

    @Test
    fun theTextOfAKilometreOnlyReminderDiffersFromATimeOnlyReminder() {
        val date = LocalDate.of(2027, 1, 5)
        val locale = java.util.Locale.getDefault()
        notifier.show(row(LogType.CHAIN_SMALL, km = 80 to DueState.Soon))
        notifier.show(row(LogType.TIRE_CHANGE, time = Triple(date, 5, DueState.Soon)))
        val kmText = text(awaitActive(maintenanceNotificationId(LogType.CHAIN_SMALL)))!!
        val timeText = text(awaitActive(maintenanceNotificationId(LogType.TIRE_CHANGE)))!!

        assertNotEquals(kmText, timeText)
        assertTrue("km text names the distance: $kmText", kmText.contains(formatOdometer(80, locale)))
        assertFalse("km text must not name a date: $kmText", kmText.contains(formatLogDate(date, locale)))
        assertTrue("time text names the date: $timeText", timeText.contains(formatLogDate(date, locale)))
        assertFalse("time text must not name the distance: $timeText", timeText.contains(ctx.getString(R.string.logbook_fmt_approx, formatOdometer(80, locale))))
    }

    @Test
    fun eachKindHasItsOwnNotification() {
        notifier.show(row(LogType.CHAIN_SMALL, km = 50 to DueState.Soon))
        notifier.show(row(LogType.SERVICE_LARGE, km = -5 to DueState.Overdue))
        awaitActive(maintenanceNotificationId(LogType.CHAIN_SMALL))
        awaitActive(maintenanceNotificationId(LogType.SERVICE_LARGE))
    }

    @Test
    fun aRowThatIsInOrderPostsNothing() {
        assertFalse(notifier.show(row(LogType.CHAIN_SMALL, km = 4000 to DueState.Ok)))
        assertNull(active(maintenanceNotificationId(LogType.CHAIN_SMALL)))
    }

    @Test
    fun clearRemovesOnlyThatKind() {
        notifier.show(row(LogType.CHAIN_SMALL, km = 50 to DueState.Soon))
        notifier.show(row(LogType.SERVICE_LARGE, km = -5 to DueState.Overdue))
        awaitActive(maintenanceNotificationId(LogType.CHAIN_SMALL))
        awaitActive(maintenanceNotificationId(LogType.SERVICE_LARGE))

        notifier.clear(LogType.CHAIN_SMALL)

        val deadline = System.currentTimeMillis() + 5_000
        while (active(maintenanceNotificationId(LogType.CHAIN_SMALL)) != null && System.currentTimeMillis() < deadline) Thread.sleep(50)
        assertNull(active(maintenanceNotificationId(LogType.CHAIN_SMALL)))
        assertNotNull(active(maintenanceNotificationId(LogType.SERVICE_LARGE)))
    }

    @Test
    fun canPostFollowsTheSystemState() {
        assertEquals(manager.areNotificationsEnabled(), notifier.canPost())
    }
}
