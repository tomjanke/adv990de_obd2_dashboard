package de.adv990de.obd2.logbook

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import de.adv990de.obd2.data.LogLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Die Entscheidung, wann die taegliche Pruefung eingeplant bzw. abgebrochen wird: nur nach dem Schalter, nie nach dem Zustand der Arbeit. */
@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceReminderSchedulerTest {

    private class FakeScheduler : MaintenanceReminderScheduler {
        val calls = mutableListOf<String>()
        override fun enable() { calls += "enable" }
        override fun disable() { calls += "disable" }
    }

    @Test
    fun `app start with the switch on enqueues the daily check`() = runTest {
        val scheduler = FakeScheduler()
        syncReminderScheduling(flowOf(true), scheduler)
        assertEquals(listOf("enable"), scheduler.calls)
    }

    @Test
    fun `app start with the switch off cancels it`() = runTest {
        val scheduler = FakeScheduler()
        syncReminderScheduling(flowOf(false), scheduler)
        assertEquals(listOf("disable"), scheduler.calls)
    }

    @Test
    fun `switching on enqueues and switching off cancels, each change once`() = runTest {
        val scheduler = FakeScheduler()
        val switch = MutableSharedFlow<Boolean>()
        val job = launch { syncReminderScheduling(switch, scheduler) }
        runCurrent()
        switch.emit(true)
        switch.emit(false)
        switch.emit(true)
        runCurrent()
        assertEquals(listOf("enable", "disable", "enable"), scheduler.calls)
        job.cancel()
    }

    @Test
    fun `the work is unique, daily and kept`() {
        assertEquals("maintenance_reminder", MAINTENANCE_REMINDER_WORK_NAME)
        assertEquals(24L, MAINTENANCE_REMINDER_PERIOD_HOURS)
    }

    // --- Fehler im Scheduler und ein endender Fluss ---

    private class ThrowingScheduler(private val failFirst: Int) : MaintenanceReminderScheduler {
        val calls = mutableListOf<String>()
        override fun enable() { calls += "enable"; if (calls.size <= failFirst) throw IllegalStateException("WorkManager not ready") }
        override fun disable() { calls += "disable"; if (calls.size <= failFirst) throw IllegalStateException("WorkManager not ready") }
    }

    @Test
    fun `a scheduler that throws is logged as a warning and the collector keeps handling later emissions`() = runTest {
        val scheduler = ThrowingScheduler(failFirst = 1)
        val logged = mutableListOf<Pair<LogLevel, String>>()
        val switch = MutableSharedFlow<Boolean>()
        val job = launch { syncReminderScheduling(switch, scheduler) { level, message -> logged += level to message } }
        runCurrent()

        switch.emit(true)    // wirft
        switch.emit(false)   // muss trotzdem ankommen
        runCurrent()

        assertEquals(listOf("enable", "disable"), scheduler.calls)
        assertEquals(1, logged.size)
        assertEquals(LogLevel.WARN, logged.single().first)
        assertTrue(logged.single().second.contains("IllegalStateException"))
        job.cancel()
    }

    @Test
    fun `a cancellation inside the scheduler is not swallowed`() = runTest {
        val scheduler = object : MaintenanceReminderScheduler {
            override fun enable() = throw kotlinx.coroutines.CancellationException("stop")
            override fun disable() {}
        }
        var reached = false
        try {
            syncReminderScheduling(flowOf(true), scheduler) { _, _ -> }
            reached = true
        } catch (_: kotlinx.coroutines.CancellationException) {
            // erwartet
        }
        assertEquals("the cancellation must end the collector", false, reached)
    }

    @Test
    fun `a flow that ends is subscribed again after the delay and later values still count`() = runTest {
        val scheduler = FakeScheduler()
        var subscriptions = 0
        val ending = kotlinx.coroutines.flow.flow {
            subscriptions++
            emit(subscriptions >= 2)   // erst "aus", nach dem Neuabonnieren "an"
        }
        val job = launch { keepReminderSchedulingInSync(ending, scheduler, retryDelayMs = 1_000) { _, _ -> } }
        runCurrent()
        assertEquals(listOf("disable"), scheduler.calls)

        advanceTimeBy(1_001)
        runCurrent()

        assertEquals(2, subscriptions)
        assertEquals(listOf("disable", "enable"), scheduler.calls)
        job.cancel()
    }

    // --- Der Lauf des Workers: ein Fehler wird einmal protokolliert ---

    @Test
    fun `a failing run writes one warning with only the exception class and does not throw`() = runTest {
        val logged = mutableListOf<Pair<LogLevel, String>>()
        runReminderCheck({ throw IllegalStateException("secret detail 12345") }) { level, message -> logged += level to message }

        assertEquals(1, logged.size)
        assertEquals(LogLevel.WARN, logged.single().first)
        assertTrue(logged.single().second.contains("IllegalStateException"))
        assertTrue("no message text of the exception in the log", !logged.single().second.contains("secret"))
    }

    @Test
    fun `a run that works writes nothing`() = runTest {
        val logged = mutableListOf<Pair<LogLevel, String>>()
        runReminderCheck({ ReminderRunResult() }) { level, message -> logged += level to message }
        assertTrue(logged.isEmpty())
    }

    @Test
    fun `a cancelled run is not swallowed by the check`() = runTest {
        try {
            runReminderCheck({ throw kotlinx.coroutines.CancellationException("stop") }) { _, _ -> }
            org.junit.Assert.fail("cancellation must propagate")
        } catch (_: kotlinx.coroutines.CancellationException) {
        }
    }
}
