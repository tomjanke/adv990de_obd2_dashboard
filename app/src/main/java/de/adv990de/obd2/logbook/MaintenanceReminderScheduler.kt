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
 * setzt) plant ein ([MaintenanceReminderScheduler.enable]) oder ab ([MaintenanceReminderScheduler.disable]). Läuft bis zum Abbruch; `Obd2Application` startet es im `@ApplicationScope`.
 */
suspend fun syncReminderScheduling(enabled: Flow<Boolean>, scheduler: MaintenanceReminderScheduler) {
    enabled.collect { if (it) scheduler.enable() else scheduler.disable() }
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

/** Der Zugang des Workers zu seinem Lauf: kein hilt-work, keine eigene `WorkerFactory` — der Worker holt sich den Lauf über diesen Einstiegspunkt. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface MaintenanceReminderEntryPoint {
    fun runner(): MaintenanceReminderRunner
}

/**
 * Der Worker der Wartungserinnerung — **dünn**: er ruft nur [MaintenanceReminderRunner.run]. Ein Fehler beendet nie die App und führt nicht zu einer Wiederholung mit Rückstau: die nächste
 * tägliche Prüfung kommt ohnehin, deshalb `success` auch nach einer Ausnahme (der Lauf hat dann nichts an den Marken geändert, die erste Änderung kommt erst nach dem Posten).
 */
class MaintenanceReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val runner = EntryPointAccessors.fromApplication(applicationContext, MaintenanceReminderEntryPoint::class.java).runner()
        try {
            runner.run()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best effort: die nächste Prüfung versucht es wieder.
        }
        return Result.success()
    }
}
