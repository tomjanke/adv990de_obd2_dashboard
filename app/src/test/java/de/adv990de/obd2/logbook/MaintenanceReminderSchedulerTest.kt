package de.adv990de.obd2.logbook

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
}
