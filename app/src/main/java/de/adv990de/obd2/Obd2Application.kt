package de.adv990de.obd2

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import de.adv990de.obd2.alarm.createAlarmNotificationChannel
import de.adv990de.obd2.crash.installCrashLogHandler
import de.adv990de.obd2.crash.CrashReportingController
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.DataRetention
import de.adv990de.obd2.data.TrackMapDownloader
import de.adv990de.obd2.di.ApplicationScope
import de.adv990de.obd2.logbook.MaintenanceReminderScheduler
import de.adv990de.obd2.logbook.createMaintenanceNotificationChannel
import de.adv990de.obd2.logbook.keepReminderSchedulingInSync
import de.adv990de.obd2.track.TrackRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class Obd2Application : Application() {

    @Inject lateinit var dataRetention: DataRetention

    @Inject lateinit var crashReporting: CrashReportingController

    @Inject lateinit var serviceController: ObdServiceController

    @Inject lateinit var trackRecorder: TrackRecorder

    @Inject lateinit var trackMapDownloader: TrackMapDownloader

    @Inject lateinit var appPreferences: AppPreferences

    @Inject lateinit var appLogRepository: AppLogRepository

    @Inject lateinit var maintenanceReminderScheduler: MaintenanceReminderScheduler

    @Inject @ApplicationScope lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        // Vor super.onCreate(): dort baut Hilt den Abhaengigkeitsgraphen auf, ein Absturz dabei soll auch einen Bericht hinterlassen. Der Handler braucht kein Hilt, nur `filesDir`.
        installCrashLogHandler(this)
        super.onCreate()
        createObdNotificationChannel(this)
        createAlarmNotificationChannel(this)
        createMaintenanceNotificationChannel(this)

        // Aufbewahrung (alte Fahrten/Log-Zeilen) einmal je Start, abseits des Main-Threads. Hilt hat die
        // Felder in super.onCreate() befuellt.
        applicationScope.launch { dataRetention.run() }

        // Eine Spur, die ein beendeter Prozess ohne Ende hinterliess, bekommt ihr Ende (letzter Punkt); verloren sind hoechstens die Punkte der letzten 15 s.
        applicationScope.launch { trackRecorder.recoverAtStart() }

        // Jeder fertige Track bekommt seine Karte, sobald ein nicht getaktetes Netz (WLAN) da ist (Entwurf `<intern>/superpowers/specs/2026-11-29-track-maps-design.md`).
        trackMapDownloader.start()

        // Sentry startet nicht von selbst (auto-init=false), sondern erst, wenn die Einstellung des Nutzers gelesen ist,
        // und folgt dem Schalter danach (QS B33). Ohne DSN im Build passiert hier nichts.
        applicationScope.launch { crashReporting.run() }

        // Der Typ des Vordergrunddienstes folgt der Einstellung "GPS-Geschwindigkeit", auch bei stehender Verbindung.
        applicationScope.launch { serviceController.keepServiceTypeCurrent() }

        // Die tägliche Prüfung der Wartungserinnerung folgt dem Schalter (Stand beim Start, jede Änderung, auch ein Import): ein, wenn er an ist, sonst ab. KEEP lässt eine bestehende Arbeit in Ruhe.
        applicationScope.launch { keepReminderSchedulingInSync(appPreferences.maintenanceRemindersEnabled, maintenanceReminderScheduler) { level, message -> appLogRepository.log(level, message) } }
    }
}
