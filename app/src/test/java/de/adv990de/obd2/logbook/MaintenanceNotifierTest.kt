package de.adv990de.obd2.logbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Die reinen Teile der Benachrichtigung der Wartungserinnerung: Kanal, Ids und die Gruende, die der Text nennt. */
class MaintenanceNotifierTest {

    private fun item(type: LogType) = MaintenanceItem(type, logEntry(type), null, null, null, 1, LocalDate.of(2026, 1, 1))

    private fun row(type: LogType, km: Pair<Int, DueState>? = null, time: Triple<LocalDate, Int, DueState>? = null) = MaintenanceRow(
        item = item(type),
        intervalKm = km?.let { 6000 },
        due = km?.let { MaintenanceDue.Planned(it.first, it.second) } ?: MaintenanceDue.NotSet,
        kmSince = null,
        intervalMonths = time?.let { 12 },
        timeDue = time?.let { TimeDue.Planned(it.first, it.second, it.third) } ?: TimeDue.NotSet,
    )

    @Test
    fun `the channel id is pinned`() {
        assertEquals("obd2_maintenance", MAINTENANCE_CHANNEL_ID)
    }

    @Test
    fun `the notification id is 2100 plus the ordinal of the kind and distinct per kind`() {
        for (type in MAINTENANCE_TYPES) assertEquals(2100 + type.ordinal, maintenanceNotificationId(type))
        assertEquals(MAINTENANCE_TYPES.size, MAINTENANCE_TYPES.map(::maintenanceNotificationId).toSet().size)
    }

    @Test
    fun `the ids stay clear of the foreground service and the alarms`() {
        assertTrue(MAINTENANCE_TYPES.all { maintenanceNotificationId(it) > 2003 })
    }

    @Test
    fun `a due kilometre rule is named as a reason`() {
        assertEquals(listOf<ReminderReason>(ReminderReason.Km(remaining = 80)), reminderReasons(row(LogType.CHAIN_SMALL, km = 80 to DueState.Soon)))
    }

    @Test
    fun `a due time rule is named as a reason`() {
        val date = LocalDate.of(2027, 1, 1)
        assertEquals(
            listOf<ReminderReason>(ReminderReason.Time(date, remainingDays = -3)),
            reminderReasons(row(LogType.TIRE_CHANGE, time = Triple(date, -3, DueState.Overdue))),
        )
    }

    @Test
    fun `both rules that are due are named, kilometres first`() {
        val date = LocalDate.of(2027, 1, 1)
        val reasons = reminderReasons(row(LogType.SERVICE_SMALL, km = -10 to DueState.Overdue, time = Triple(date, 5, DueState.Soon)))
        assertEquals(listOf(ReminderReason.Km(-10), ReminderReason.Time(date, 5)), reasons)
    }

    @Test
    fun `a rule that is in order is not named`() {
        val date = LocalDate.of(2027, 1, 1)
        val reasons = reminderReasons(row(LogType.SERVICE_SMALL, km = 4000 to DueState.Ok, time = Triple(date, 5, DueState.Soon)))
        assertEquals(listOf<ReminderReason>(ReminderReason.Time(date, 5)), reasons)
    }

    @Test
    fun `a row without any rule has no reason`() {
        assertTrue(reminderReasons(row(LogType.SERVICE_SMALL)).isEmpty())
    }
}
