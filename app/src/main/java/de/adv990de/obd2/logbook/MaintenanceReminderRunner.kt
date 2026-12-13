package de.adv990de.obd2.logbook

import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import de.adv990de.obd2.data.LogbookOdometer
import de.adv990de.obd2.data.VehicleLogRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import javax.inject.Inject

/** Warum ein Lauf nichts getan hat. */
enum class ReminderSkip { SWITCH_OFF, NOTIFICATIONS_BLOCKED }

/** Was ein Lauf getan hat: die gemeldeten Arten, die, deren Meldung nicht gepostet werden konnte ([failed]), und der Grund, wenn nichts getan wurde ([skipped]). */
data class ReminderRunResult(val sent: List<LogType> = emptyList(), val failed: Set<LogType> = emptySet(), val skipped: ReminderSkip? = null)

/** Wie lange der Lauf auf den GPS-Zähler wartet, wenn die App gerade erst gestartet ist: danach gilt der Stand des Logbuchs allein (die Schätzung ist dann zu niedrig, nie zu hoch). */
private const val ODOMETER_WAIT_MS = 5_000L

/**
 * Der Lauf der Wartungserinnerung (Phase B, Entwurf `2026-12-13-maintenance-by-time-design.md`): ein Aufruf = eine Prüfung aller Arten. Reine Koordination ohne Android — der Worker
 * ([MaintenanceReminderWorker]) ruft nur [run], die Regeln stehen in [remindersToSend] und [nextMarks], der Rest sind Quellen, die der Test einspeist.
 *
 * Ablauf: Schalter aus → nichts (keine Marken). Benachrichtigungen gesperrt → **nichts, auch keine Marken**: sonst ginge die Erinnerung verloren, die der Nutzer nach dem Erlauben erwartet.
 * Sonst die Zeilen genau wie die Oberfläche ([maintenanceRows] mit dem **geschätzten** Stand aus dem höchsten Logbuch-Stand plus dem GPS-Zähler, [estimateKm], und dem heutigen Tag), je fällige
 * Art eine Meldung; eine Art, deren Meldung nicht gepostet werden konnte (Ausnahme oder `false`), behält ihre alte Marke und wird beim nächsten Lauf erneut gemeldet. Arten, die wieder in Ordnung
 * sind, verlieren Marke und Meldung.
 *
 * **Grenze:** der Zähler zählt nur bei verbundener Sitzung mit GPS-Geschwindigkeit, die Fälligkeit in Kilometern kann der Wirklichkeit also hinterherhinken (wie die Zeile im Logbuch).
 */
class MaintenanceReminderRunner internal constructor(
    private val preferences: AppPreferences,
    private val loadEntries: suspend () -> List<LogEntry>,
    private val loadOdometer: suspend () -> GpsOdometer?,
    private val notifier: MaintenanceNotifier,
    private val today: () -> LocalDate,
    private val log: suspend (LogLevel, String) -> Unit,
) {

    @Inject
    constructor(
        preferences: AppPreferences,
        logbook: VehicleLogRepository,
        odometer: LogbookOdometer,
        notifier: MaintenanceNotifier,
        appLog: AppLogRepository,
    ) : this(
        preferences = preferences,
        loadEntries = { logbook.all() },
        // Der Zähler ist erst nach dem Laden von Speicher und Logbuch bereit; ein frisch gestarteter Prozess wartet kurz darauf.
        loadOdometer = { withTimeoutOrNull(ODOMETER_WAIT_MS) { odometer.counter.filterNotNull().first() } },
        notifier = notifier,
        today = { LocalDate.now() },
        log = { level, message -> appLog.log(level, message) },
    )

    suspend fun run(): ReminderRunResult {
        if (!preferences.maintenanceRemindersEnabled.first()) return ReminderRunResult(skipped = ReminderSkip.SWITCH_OFF)
        if (!notifier.canPost()) return ReminderRunResult(skipped = ReminderSkip.NOTIFICATIONS_BLOCKED)

        val items = maintenanceStatus(loadEntries())
        // Derselbe Stand wie die Oberfläche (`LogbookViewModel.maintenance`): der höchste Logbuch-Stand, mit dem GPS-Zähler zur Schätzung.
        val logged = items.firstOrNull()?.currentKm
        val estimated = estimateKm(logged, if (logged != null) loadOdometer() else null)
        val rows = maintenanceRows(items, preferences.maintenanceIntervals.first(), estimated, preferences.maintenanceTimeIntervals.first(), today())

        val marks = preferences.maintenanceReminderMarks.first()
        val sent = mutableListOf<LogType>()
        val failed = mutableSetOf<LogType>()
        for (row in remindersToSend(rows, marks)) {
            val type = row.item.type
            val posted = try {
                notifier.show(row)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log(LogLevel.WARN, "Maintenance reminder for $type could not be posted: ${e.javaClass.simpleName}")
                false
            }
            if (posted) {
                sent += type
                log(LogLevel.INFO, "Maintenance reminder sent: $type (${overallState(row)})")
            } else {
                failed += type
            }
        }

        val next = nextMarks(rows, marks, skip = failed)
        // Eine Art, die wieder in Ordnung ist, nimmt ihre alte Meldung zurück.
        for (type in marks.keys) if (type !in next) notifier.clear(type)
        if (next != marks) preferences.setMaintenanceReminderMarks(next)
        return ReminderRunResult(sent = sent, failed = failed)
    }
}
