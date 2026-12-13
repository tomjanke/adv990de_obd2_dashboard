package de.adv990de.obd2.logbook

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.res.Resources
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import de.adv990de.obd2.ObdForegroundService
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.logbook.formatLogDate
import de.adv990de.obd2.ui.logbook.formatOdometer
import de.adv990de.obd2.ui.logbook.labelRes
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

/**
 * Die Id des Kanals der Wartungserinnerung. **Persistierter Zustand — nie umbenennen:** der Nutzer stellt Ton und Nicht stören in den Systemeinstellungen dieses Kanals ein; eine andere Id
 * legte einen zweiten Kanal an und ließe seine Wahl beim alten zurück.
 */
internal const val MAINTENANCE_CHANNEL_ID = "obd2_maintenance"

/** Die erste Benachrichtigungs-Id der Wartungserinnerung; je Art `2100 + LogType.ordinal`. Der Dienst hat 1, die Alarme 2001 bis 2003. **Persistierter Zustand — nie ändern.** */
private const val MAINTENANCE_NOTIFICATION_ID_BASE = 2100

/** Je Wartungsart eine feste Id: eine neue Meldung derselben Art ersetzt die alte, die Arten stehen nebeneinander. */
internal fun maintenanceNotificationId(type: LogType): Int = MAINTENANCE_NOTIFICATION_ID_BASE + type.ordinal

/**
 * Legt den Kanal der Wartungserinnerung an (idempotent; was der Nutzer am Kanal eingestellt hat, bleibt). Wie [de.adv990de.obd2.alarm.createAlarmNotificationChannel] eine Funktion für
 * `Obd2Application` UND die Tests. `IMPORTANCE_DEFAULT`: eine Wartung ist keine Gefahr, sie darf einen Ton machen, aber nicht als Heads-up über die Fahrt springen. Kein SDK_INT-Guard: minSdk 26.
 */
fun createMaintenanceNotificationChannel(context: Context) {
    val channel = NotificationChannel(MAINTENANCE_CHANNEL_ID, context.getString(R.string.notif_maintenance_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

/**
 * Warum eine Art gemeldet wird: eine Regel, die fällig ist (bald oder überfällig). [Km] trägt den Rest in Kilometern (0 oder negativ = erreicht bzw. überschritten, gegen den **geschätzten** Stand),
 * [Time] das Fälligkeitsdatum und den Rest in Tagen.
 */
sealed interface ReminderReason {
    data class Km(val remaining: Int) : ReminderReason
    data class Time(val dueDate: LocalDate, val remainingDays: Int) : ReminderReason
}

/** Die fälligen Regeln von [row] in der Reihenfolge Kilometer, Zeit — die Regeln in Ordnung, ohne Intervall oder ohne Bezugseintrag nennt die Meldung nicht. Rein, JVM-getestet. */
fun reminderReasons(row: MaintenanceRow): List<ReminderReason> = buildList {
    (row.due as? MaintenanceDue.Planned)?.takeIf { it.state != DueState.Ok }?.let { add(ReminderReason.Km(it.remainingKm)) }
    (row.timeDue as? TimeDue.Planned)?.takeIf { it.state != DueState.Ok }?.let { add(ReminderReason.Time(it.dueDate, it.remainingDays)) }
}

/**
 * Die Benachrichtigung der Wartungserinnerung als Naht: der [MaintenanceReminderRunner] kennt nur sie (JVM-Tests mit einer Attrappe), Hilt liefert [AndroidMaintenanceNotifier].
 */
interface MaintenanceNotifier {
    /** Darf gerade gepostet werden? Falsch bei gesperrten Benachrichtigungen (auch ohne die Berechtigung `POST_NOTIFICATIONS`): dann ändert ein Lauf nichts, auch keine Marke. */
    fun canPost(): Boolean

    /** Meldet [row] (ihre Gesamtstufe steht im Text). `true` = gepostet; `false` = nicht gepostet (der Lauf behält dann die alte Marke). Darf eine Ausnahme werfen: der Lauf fängt sie. */
    fun show(row: MaintenanceRow): Boolean

    /** Nimmt die Meldung der Art zurück (die Art ist wieder in Ordnung). */
    fun clear(type: LogType)
}

/**
 * Die Systembenachrichtigung je Wartungsart. Kategorie `CATEGORY_STATUS` wie bei den Alarmen (`CATEGORY_ALARM` könnte Nicht stören umgehen, das entscheidet der Nutzer am Kanal), Antippen öffnet die App
 * ([ObdForegroundService.openAppIntent]), `setAutoCancel(true)` räumt sie dabei ab. Der Titel nennt die Art und die Stufe, der Text die fälligen Regeln mit den Wörtern des Logbuchs („fällig in ca. 80 km“).
 */
class AndroidMaintenanceNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) : MaintenanceNotifier {

    override fun canPost(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    override fun show(row: MaintenanceRow): Boolean {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        val state = overallState(row)?.takeIf { it != DueState.Ok } ?: return false
        val resources = context.resources
        val kind = resources.getString(row.item.type.labelRes())
        val title = resources.getString(if (state == DueState.Overdue) R.string.notif_maintenance_title_overdue else R.string.notif_maintenance_title_soon, kind)
        val notification = NotificationCompat.Builder(context, MAINTENANCE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_warning)
            .setContentTitle(title)
            .setContentText(reminderText(resources, reminderReasons(row), Locale.getDefault()))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context, 0, ObdForegroundService.openAppIntent(context),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .build()
        val id = maintenanceNotificationId(row.item.type)
        // Eine höhere Stufe soll als NEUE Meldung erscheinen und nicht als stilles Update der alten (wie bei den Alarmen; ob ein Update am Gerät lautlos bliebe, ist nicht gemessen).
        manager.cancel(id)
        return try {
            manager.notify(id, notification)
            true
        } catch (_: SecurityException) {
            // Die Berechtigung fehlt trotz der Prüfung oben (Entzug dazwischen): nicht gepostet, der Lauf behält die Marke.
            false
        }
    }

    override fun clear(type: LogType) {
        NotificationManagerCompat.from(context).cancel(maintenanceNotificationId(type))
    }
}

/** Der Text der Meldung: die fälligen Regeln mit den Wörtern des Logbuchs, durch „ · “ getrennt. Die Kilometer sind geschätzt und stehen darum immer als „ca.“. */
internal fun reminderText(resources: Resources, reasons: List<ReminderReason>, locale: Locale): String =
    reasons.map { reason ->
        when (reason) {
            is ReminderReason.Km -> when {
                reason.remaining > 0 -> resources.getString(R.string.logbook_due_in, resources.getString(R.string.logbook_fmt_approx, formatOdometer(reason.remaining, locale)))
                reason.remaining == 0 -> resources.getString(R.string.logbook_due_now)
                else -> resources.getString(R.string.logbook_due_overdue, resources.getString(R.string.logbook_fmt_approx, formatOdometer(-reason.remaining, locale)))
            }
            is ReminderReason.Time -> when {
                reason.remainingDays > 0 -> resources.getString(R.string.logbook_due_date, formatLogDate(reason.dueDate, locale))
                reason.remainingDays == 0 -> resources.getString(R.string.logbook_due_now)
                else -> resources.getQuantityString(R.plurals.logbook_due_days_overdue, -reason.remainingDays, -reason.remainingDays)
            }
        }
    }.reduceOrNull { a, b -> resources.getString(R.string.logbook_row_join, a, b) }.orEmpty()
