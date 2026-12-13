package de.adv990de.obd2.logbook

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.data.VehicleLogRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Die Wartungserinnerung am Gerät, ohne `work-testing`: die echte Planung über WorkManager (eindeutige periodische Arbeit, 24 Stunden, KEEP, Abbruch), der Lauf über den Hilt-Einstiegspunkt
 * mit der echten Datenbank, dem Test-DataStore und der echten Systembenachrichtigung — und der Worker selbst als einmalige Arbeit über den echten WorkManager.
 *
 * Erteilt wird die Berechtigung `POST_NOTIFICATIONS` nur, nie entzogen (das beendete den Testprozess).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class MaintenanceReminderWorkerDeviceTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val permissionRule: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    @BindValue
    @JvmField
    val obdRepository: ObdRepository = idleObdRepository()

    @Inject lateinit var preferences: AppPreferences

    @Inject lateinit var logbook: VehicleLogRepository

    @Inject lateinit var scheduler: MaintenanceReminderScheduler

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val workManager: WorkManager get() = WorkManager.getInstance(ctx)
    private val manager: NotificationManager get() = ctx.getSystemService(NotificationManager::class.java)
    private val chainId = maintenanceNotificationId(LogType.CHAIN_SMALL)

    @Before
    fun setUp() {
        hiltRule.inject()
        createMaintenanceNotificationChannel(ctx)
        manager.cancel(chainId)
        workManager.cancelUniqueWork(MAINTENANCE_REMINDER_WORK_NAME).result.get(10, TimeUnit.SECONDS)
        val deadline = System.currentTimeMillis() + 5_000
        while (!manager.areNotificationsEnabled() && System.currentTimeMillis() < deadline) Thread.sleep(50)
    }

    @After
    fun tearDown() {
        workManager.cancelUniqueWork(MAINTENANCE_REMINDER_WORK_NAME)
        manager.cancel(chainId)
    }

    private fun infos(): List<WorkInfo> = workManager.getWorkInfosForUniqueWork(MAINTENANCE_REMINDER_WORK_NAME).get(10, TimeUnit.SECONDS)

    private fun notificationActive(): Boolean = manager.activeNotifications.any { it.id == chainId && it.packageName == ctx.packageName }

    private fun awaitNotification() {
        val deadline = System.currentTimeMillis() + 10_000
        while (!notificationActive() && System.currentTimeMillis() < deadline) Thread.sleep(50)
        assertTrue("no maintenance notification (allowed=${manager.areNotificationsEnabled()})", notificationActive())
    }

    /** Kettenpflege bei 1000 km (Intervall 1000 km) und Tanken bei 1950 km: noch 50 km, also "bald fällig". */
    private fun prepareDueChain() = runBlocking {
        val today = LocalDate.now()
        logbook.save(LogEntry(0, LogType.CHAIN_SMALL, today, 1_000, null, null, null, null, null))
        logbook.save(LogEntry(0, LogType.FUEL, today, 1_950, 10_000, true, null, null, null))
        preferences.setMaintenanceInterval(LogType.CHAIN_SMALL, 1_000)
        preferences.setMaintenanceRemindersEnabled(true)
    }

    // --- Planung ---

    @Test
    fun enablingPlansOneUniquePeriodicWorkOf24Hours() {
        scheduler.enable()

        val infos = infos()
        assertEquals(1, infos.size)
        // Eine periodische Arbeit ohne Bedingungen startet sofort: ENQUEUED oder schon RUNNING.
        assertTrue("state ${infos.single().state}", infos.single().state in setOf(WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING))
        assertEquals(TimeUnit.HOURS.toMillis(MAINTENANCE_REMINDER_PERIOD_HOURS), infos.single().periodicityInfo?.repeatIntervalMillis)
    }

    @Test
    fun enablingAgainKeepsTheExistingWork() {
        scheduler.enable()
        val first = infos().single().id

        scheduler.enable()

        assertEquals("KEEP: the same work stays", first, infos().single().id)
        assertEquals(1, infos().size)
    }

    @Test
    fun disablingCancelsTheWork() {
        scheduler.enable()
        scheduler.disable()

        assertTrue(infos().all { it.state == WorkInfo.State.CANCELLED })
    }

    // --- Lauf ---

    @Test
    fun theRunnerFromTheEntryPointPostsOnceAndRemembersIt() {
        prepareDueChain()
        val runner = EntryPointAccessors.fromApplication(ctx, MaintenanceReminderEntryPoint::class.java).runner()

        val first = runBlocking { runner.run() }
        assertEquals(listOf(LogType.CHAIN_SMALL), first.sent)
        awaitNotification()
        assertEquals(mapOf(LogType.CHAIN_SMALL to DueState.Soon), runBlocking { preferences.maintenanceReminderMarks.first() })

        val second = runBlocking { runner.run() }
        assertTrue("the second run must not remind again", second.sent.isEmpty())
    }

    @Test
    fun withTheSwitchOffTheRunnerDoesNothing() {
        prepareDueChain()
        runBlocking { preferences.setMaintenanceRemindersEnabled(false) }
        val runner = EntryPointAccessors.fromApplication(ctx, MaintenanceReminderEntryPoint::class.java).runner()

        val result = runBlocking { runner.run() }

        assertEquals(ReminderSkip.SWITCH_OFF, result.skipped)
        assertTrue(!notificationActive())
    }

    @Test
    fun theWorkerRunsThroughTheRealWorkManagerAndPosts() {
        prepareDueChain()
        val request = OneTimeWorkRequestBuilder<MaintenanceReminderWorker>().build()
        workManager.enqueue(request).result.get(10, TimeUnit.SECONDS)

        val deadline = System.currentTimeMillis() + 30_000
        var state = workManager.getWorkInfoById(request.id).get(10, TimeUnit.SECONDS)?.state
        while (state != WorkInfo.State.SUCCEEDED && System.currentTimeMillis() < deadline) {
            Thread.sleep(100)
            state = workManager.getWorkInfoById(request.id).get(10, TimeUnit.SECONDS)?.state
        }
        assertEquals(WorkInfo.State.SUCCEEDED, state)
        assertNotNull(state)
        awaitNotification()
        assertEquals(mapOf(LogType.CHAIN_SMALL to DueState.Soon), runBlocking { preferences.maintenanceReminderMarks.first() })
    }
}
