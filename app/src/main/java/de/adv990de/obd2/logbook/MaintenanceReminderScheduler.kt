package de.adv990de.obd2.logbook

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.LogLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Der Name der eindeutigen, periodischen Arbeit der Wartungserinnerung. **Persistierter Zustand (WorkManager merkt ihn über Neustarts) — nie umbenennen.** */
const val MAINTENANCE_REMINDER_WORK_NAME = "maintenance_reminder"

/** Die Prüfung läuft einmal je 24 Stunden. */
const val MAINTENANCE_REMINDER_PERIOD_HOURS = 24L

/**
 * Plant die tägliche Prüfung ein bzw. ab. Eine Naht, damit die Entscheidung ([syncReminderScheduling]) ohne WorkManager testbar ist; die Umsetzung ist [WorkManagerReminderScheduler].
 * Beide Aufrufe sind idempotent.
 */
interface MaintenanceReminderScheduler {
    fun enable()
    fun disable()
}

/**
 * Hält die Planung gleich dem Schalter: jeder Wert des Flusses (der erste ist der Stand beim App-Start, dann jede Änderung — auch ein Import aus einem Paket, der den Schalter ohne die Oberfläche
 * setzt) plant ein ([MaintenanceReminderScheduler.enable]) oder ab ([MaintenanceReminderScheduler.disable]). Läuft, bis der Fluss endet oder die Coroutine abgebrochen wird.
 *
 * **Ein Fehler des Planers beendet nie die App und nie diesen Sammler:** jede Ausnahme außer der Abbruch-Ausnahme wird als WARN über [log] gemeldet, der nächste Wert wird wieder behandelt
 * (WorkManager kann beim Start einen Fehler melden, etwa eine noch nicht bereite Datenbank).
 */
suspend fun syncReminderScheduling(
    enabled: Flow<Boolean>,
    scheduler: MaintenanceReminderScheduler,
    log: suspend (LogLevel, String) -> Unit = { _, _ -> },
) {
    enabled.collect { on ->
        try {
            if (on) scheduler.enable() else scheduler.disable()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log(LogLevel.WARN, "Maintenance reminder scheduling failed (${if (on) "enable" else "disable"}): ${e.javaClass.simpleName}")
        }
    }
}

/** Wartezeit, bevor ein beendeter Fluss des Schalters neu abonniert wird. */
const val REMINDER_RESUBSCRIBE_DELAY_MS = 60_000L

/**
 * [syncReminderScheduling] für die Laufzeit der App: **endet der Fluss, wird er nach [retryDelayMs] neu abonniert.** Der Schalter-Fluss der `AppPreferences` wandelt einen E/A-Fehler in Standardwerte
 * (aus) um und **endet danach** (`catch` auf dem DataStore-Fluss) — ohne Neuabonnieren sähe der Sammler nie wieder eine Änderung, und die Planung bliebe bis zum nächsten App-Start stehen.
 * Der Preis: auf den Standardwert „aus“ eines solchen Fehlers folgt `disable()`, der nächste lesbare Wert „an“ plant wieder ein (die 24 Stunden beginnen dann neu). Die Abbruch-Ausnahme geht durch.
 */
suspend fun keepReminderSchedulingInSync(
    enabled: Flow<Boolean>,
    scheduler: MaintenanceReminderScheduler,
    retryDelayMs: Long = REMINDER_RESUBSCRIBE_DELAY_MS,
    log: suspend (LogLevel, String) -> Unit = { _, _ -> },
) {
    while (true) {
        syncReminderScheduling(enabled, scheduler, log)
        delay(retryDelayMs)
    }
}

/**
 * Die Planung über WorkManager: eine **eindeutige** periodische Arbeit ([MAINTENANCE_REMINDER_WORK_NAME], alle [MAINTENANCE_REMINDER_PERIOD_HOURS] Stunden) mit
 * [ExistingPeriodicWorkPolicy.KEEP] — ein erneutes Einplanen (jeder App-Start) lässt die bestehende Arbeit und ihren Takt in Ruhe. Keine Bedingungen (kein Netz, kein Laden): die Prüfung
 * ist rein lokal und leicht. Die Ausführung bestimmt Android (Doze, Hersteller-Energiesparen können sie verschieben; nicht gemessen).
 */
class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : MaintenanceReminderScheduler {

    override fun enable() {
        val request = PeriodicWorkRequestBuilder<MaintenanceReminderWorker>(MAINTENANCE_REMINDER_PERIOD_HOURS, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(MAINTENANCE_REMINDER_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    override fun disable() {
        WorkManager.getInstance(context).cancelUniqueWork(MAINTENANCE_REMINDER_WORK_NAME)
    }
}

/**
 * Ein Lauf der täglichen Prüfung für den Worker: ein Fehler (außer der Abbruch-Ausnahme) beendet nichts und wird **einmal** als WARN protokolliert — nur die Art des Fehlers (Klassenname), kein
 * Text und keine Daten. Die nächste tägliche Prüfung versucht es wieder. Eine eigene Funktion, damit sie ohne WorkManager testbar ist.
 */
suspend fun runReminderCheck(run: suspend () -> ReminderRunResult, log: suspend (LogLevel, String) -> Unit) {
    try {
        run()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log(LogLevel.WARN, "Maintenance reminder check failed: ${e.javaClass.simpleName}")
    }
}

/**
 * Der Zugang des Workers zu seinem Lauf: kein hilt-work, keine eigene `WorkerFactory` — der Worker holt sich den Lauf über diesen Einstiegspunkt.
 * **Die Klasse [MaintenanceReminderWorker] (Name und Paket) steht im WorkManager-Datenbestand — nie umbenennen oder verschieben**, sonst findet WorkManager die geplante Arbeit nicht mehr.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface MaintenanceReminderEntryPoint {
    fun runner(): MaintenanceReminderRunner

    fun appLog(): AppLogRepository
}

/**
 * Der Worker der Wartungserinnerung — **dünn**: er ruft nur [runReminderCheck]. Ein Fehler beendet nie die App und führt nicht zu einer Wiederholung mit Rückstau: die nächste tägliche Prüfung kommt
 * ohnehin, deshalb `success` auch nach einer Ausnahme (der Lauf hat dann nichts an den Marken geändert, die erste Änderung kommt erst nach dem Posten).
 */
class MaintenanceReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(applicationContext, MaintenanceReminderEntryPoint::class.java)
        runReminderCheck({ entryPoint.runner().run() }) { level, message -> entryPoint.appLog().log(level, message) }
        return Result.success()
    }
}
