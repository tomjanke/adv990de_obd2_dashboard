package de.adv990de.obd2

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.di.ApplicationScope
import de.adv990de.obd2.location.LocationPermissions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether [ObdForegroundService] should request the `location` foreground-service type on this (re)connect.
 * Both conditions are required: the user opted in, and the app holds a location permission (from API 34 on,
 * `startForeground()` throws a SecurityException for a location-type service without one).
 *
 * The background-location permission ("Allow all the time") is deliberately NOT needed: a service of this type that was
 * started while the app is visible keeps the foreground location access when the app goes to the background — measured on a
 * Pixel 8 Pro (Android 17, 2026-11-10): with the type the GPS registration stays active after Home, without it it turns inactive.
 */
internal fun shouldIncludeLocationServiceType(useGpsSpeed: Boolean, hasLocationPermission: Boolean): Boolean =
    useGpsSpeed && hasLocationPermission

/**
 * Ob der laufende Dienst neu gestartet werden muss, weil sich der gewuenschte Typ geaendert hat.
 *
 * Der Typ wird beim Start gewaehlt ([ObdServiceController.start]). Schaltet der Nutzer die GPS-Geschwindigkeit ein oder erteilt den Standort,
 * waehrend die Verbindung steht, behielt der Dienst den alten Typ bis zur naechsten Verbindung. Ein erneuter Start mit dem neuen Typ
 * aktualisiert ihn (`startForeground()` darf mehrfach gerufen werden).
 *  - Nur ein LAUFENDER Dienst ([runningIncludesLocation] != null): ein abgelehnter oder beendeter wird nicht von selbst wieder gestartet.
 *  - Nur ab API 34 ([ForegroundStartMode.TYPED]): davor kennt `startForeground()` keinen Typ, es gilt der aus dem Manifest.
 */
internal fun shouldRefreshServiceType(
    runningIncludesLocation: Boolean?,
    wantsLocation: Boolean,
    startMode: ForegroundStartMode,
): Boolean = startMode == ForegroundStartMode.TYPED && runningIncludesLocation != null && runningIncludesLocation != wantsLocation

/**
 * Fuehrt [block] aus, das den Vordergrunddienst anfordert, und liefert die Ausnahme zurueck, wenn Android den
 * Start ablehnt — sonst `null`. Zwei Ablehnungen sind bekannt und kein Programmfehler:
 *  - [IllegalStateException]: ab API 31 darf eine App im Hintergrund keinen Vordergrunddienst mehr starten
 *    (`ForegroundServiceStartNotAllowedException`, eine Unterklasse; die Oberklasse faengt es auch auf aelteren
 *    APIs, ohne die API-31-Klasse zu referenzieren);
 *  - [SecurityException]: dem Dienst-Typ fehlt eine Berechtigung (Bluetooth, Standort).
 * Alles andere (NPE, IllegalArgument ...) laeuft durch: das waere ein Fehler im Code, kein abgelehnter Start.
 */
internal inline fun catchingForegroundStart(block: () -> Unit): Exception? =
    try {
        block()
        null
    } catch (e: IllegalStateException) {
        e
    } catch (e: SecurityException) {
        e
    }

/**
 * Das eine Verhalten rund um den Vordergrunddienst (B1/B4): starten, stoppen, die Sitzung des Nutzers beenden.
 *
 * Vorher standen Start (im `ConnectionCoordinator` UND im `SettingsViewModel`), Stopp (dreimal) und die Trennung
 * "auf Wunsch des Nutzers" nebeneinander — und keine Stelle fing ab, dass `startForegroundService()` ab API 31 im
 * Hintergrund eine Ausnahme wirft. Die landete im `catch` des Verbindungsaufbaus: eine STEHENDE Verbindung wurde als
 * "Reconnect-Versuch fehlgeschlagen" geloggt und `Connected` blieb aus.
 *
 * `@Singleton`, seit er die Bedarfe haelt (OBD-Sitzung und Streckenaufzeichnung, [ForegroundDemand]): mehrere Instanzen haetten je eigene Bedarfe und einen eigenen `Mutex`. Der `@ApplicationScope` ueberlebt Activity und ViewModels,
 * was [endSessionInBackground] braucht — eine zerstoerte Activity kann keine eigene Coroutine mehr halten.
 */
@Singleton
class ObdServiceController @Inject constructor(
    private val obdRepository: ObdRepository,
    private val appPreferences: AppPreferences,
    @ApplicationContext private val appContext: Context,
    private val appLogRepository: AppLogRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {

    private val mutex = Mutex()
    private var demand = ForegroundDemand()

    /** Wer den Dienst gerade will. Nur zum Lesen (Tests); geaendert wird nur ueber [setObd] und [setTrack]. */
    internal val currentDemand: ForegroundDemand get() = demand

    /**
     * Die OBD-Sitzung will den Dienst ([on] = `true`) oder nicht mehr. Der **eine Ort** der Bedarfe (zusammen mit [setTrack]): jede Aenderung startet den Dienst neu mit dem
     * neuen Bedarf (Typ und Benachrichtigung, `startForeground()` darf mehrfach laufen) oder beendet ihn, wenn keiner mehr etwas will. Aenderungen laufen unter einem `Mutex`, damit
     * zwei zugleich (Verbinden und Aufzeichnen) sich nicht ueberholen. Wirft nicht, wenn Android den Start ablehnt (der Grund steht im App-Log).
     */
    suspend fun setObd(on: Boolean) = change { it.copy(obd = on) }

    /** Die Streckenaufzeichnung will den Dienst oder nicht mehr, s. [setObd]. */
    suspend fun setTrack(on: Boolean) = change { it.copy(track = on) }

    private suspend fun change(edit: (ForegroundDemand) -> ForegroundDemand) = mutex.withLock {
        demand = edit(demand)
        if (demand.any) requestStart(demand, obdWantsLocation()) else stopService()
    }

    /**
     * Fordert den Vordergrunddienst fuer die OBD-Sitzung an ([setObd]). Wirft nicht, wenn Android das ablehnt: Die Verbindung steht dann trotzdem, und die App laeuft weiter — nur ohne Schutz davor,
     * im Hintergrund beendet zu werden. GPS-Geschwindigkeit bei Display aus oder einer anderen App davor braucht den Typ `location` beim Start ([foregroundServiceType]) — nicht den Hintergrund-Standort.
     */
    suspend fun start() = setObd(true)

    /** Ob die OBD-Sitzung JETZT den Typ `location` braucht: GPS-Geschwindigkeit an UND ein Standort erteilt (genau oder ungefaehr). */
    private suspend fun obdWantsLocation(): Boolean = shouldIncludeLocationServiceType(
        useGpsSpeed = appPreferences.useGpsSpeed.first(),
        hasLocationPermission = LocationPermissions.hasAnyLocation(appContext),
    )

    private suspend fun requestStart(demand: ForegroundDemand, obdWantsLocation: Boolean) {
        val refused = catchingForegroundStart {
            appContext.startForegroundService(ObdForegroundService.startIntent(appContext, demand, obdWantsLocation))
        }
        if (refused != null) appLogRepository.log(LogLevel.WARN, startFailureMessage(refused))
    }

    /**
     * Gleicht den Typ eines LAUFENDEN Dienstes mit dem jetzt gewuenschten ab (s. [shouldRefreshServiceType]). Es zaehlt nur der Typ `location` — jede Aenderung des Bedarfs
     * startet den Dienst ohnehin neu. Sonst passiert nichts: es ist billig und darf oft gerufen werden.
     */
    internal suspend fun refreshServiceType(startMode: ForegroundStartMode = ObdForegroundService.resolveForegroundStartMode()) = mutex.withLock {
        val wanted = demand
        if (!wanted.any) return@withLock
        val obdLocation = obdWantsLocation()
        val wantsLocation = hasLocationType(foregroundServiceType(wanted, obdLocation))
        if (shouldRefreshServiceType(ObdForegroundService.runningIncludesLocation, wantsLocation, startMode)) requestStart(wanted, obdLocation)
    }

    /** Wie [refreshServiceType], aber ein Fehler steht im App-Log statt als Ausnahme beim Aufrufer (nur die Abbruch-Ausnahme wird weitergereicht). */
    private suspend fun refreshServiceTypeSafely(startMode: ForegroundStartMode) {
        try {
            refreshServiceType(startMode)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            appLogRepository.log(LogLevel.WARN, "Updating the service type failed: ${e.javaClass.simpleName}: ${e.message ?: "-"}")
        }
    }

    /** Fuer Aufrufer ohne eigene Coroutine (`MainActivity.onResume`: eine Berechtigung kann sich ausserhalb der App geaendert haben). Wirft nie. */
    internal fun refreshServiceTypeInBackground(startMode: ForegroundStartMode = ObdForegroundService.resolveForegroundStartMode()) {
        scope.launch { refreshServiceTypeSafely(startMode) }
    }

    /**
     * Haelt den Typ des Dienstes aktuell, solange die Sammlung laeuft: bei jeder Aenderung der Einstellung "GPS-Geschwindigkeit" (nicht bei
     * gleichem Wert). Die Berechtigung hat keinen Flow — sie prueft [refreshServiceTypeInBackground] beim Zurueckkehren in die App.
     */
    internal suspend fun keepServiceTypeCurrent(startMode: ForegroundStartMode = ObdForegroundService.resolveForegroundStartMode()) {
        appPreferences.useGpsSpeed.distinctUntilChanged().collect { refreshServiceTypeSafely(startMode) }
    }

    /** Die OBD-Sitzung will den Dienst nicht mehr ([setObd]); er laeuft weiter, solange eine Aufzeichnung ihn braucht. Trennt die Verbindung NICHT. */
    suspend fun stop() = setObd(false)

    private fun stopService() {
        appContext.stopService(ObdForegroundService.stopIntent(appContext))
    }

    /**
     * Beendet die Sitzung auf Wunsch des Nutzers: trennen (als Nutzer-Trennung, damit keine Wiederverbindung
     * dagegenarbeitet) und den Dienst stoppen, **sofern keine Aufzeichnung ihn braucht**. Die Trennung laeuft zu Ende, auch wenn der Aufrufer abgebrochen wird
     * (z. B. weil die Coroutine des Dienstes mit `onDestroy` stirbt) — sonst bliebe der Adapter belegt. Der Dienst
     * wird auch gestoppt, wenn die Trennung scheitert.
     */
    suspend fun endSession() {
        // Eine Demo, die hier endet (Band, Einstellungen, "Beenden", Wegwischen), schreibt genau eine Zeile; gelesen VOR dem Trennen (danach ist sie keine Demo mehr).
        val wasDemo = obdRepository.isDemo
        try {
            if (wasDemo) appLogRepository.log(LogLevel.INFO, "Demo ended")
            withContext(NonCancellable) { obdRepository.disconnectByUser() }
        } finally {
            // Unabbrechbar: setObd wartet auf den Mutex, und ein abgebrochener Aufrufer liesse das sonst ausfallen (der Adapter ist getrennt, der Dienst liefe weiter).
            withContext(NonCancellable) { stop() }
        }
    }

    /**
     * Wie [endSession], aber ein Fehler steht im App-Log statt als Ausnahme beim Aufrufer (nur die Abbruch-Ausnahme des Aufrufers
     * wird weitergereicht). Fuer Aufrufer, die danach weitermachen muessen — "Beenden" schliesst die Activity, auch wenn das
     * Trennen scheiterte (UID-20); ein ungefangener Fehler in der Komposition-Coroutine beendete sonst den Prozess und liess
     * das Beenden unvollendet. Der Dienst wird dank [endSession] auch bei einem Fehler gestoppt.
     */
    suspend fun endSessionSafely() {
        try {
            endSession()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            appLogRepository.log(LogLevel.WARN, "Ending the session failed: ${e.javaClass.simpleName}: ${e.message ?: "-"}")
        }
    }

    /**
     * Wie [endSessionSafely], fuer Aufrufer ohne eigene Coroutine (`Activity.onDestroy`). Wirft nie: ein Fehler steht im
     * App-Log, statt im ungefangenen Scope den Prozess zu beenden.
     */
    fun endSessionInBackground() {
        scope.launch { endSessionSafely() }
    }

    /** Der Dienst meldet, dass sein eigenes `startForeground()` abgelehnt wurde (er beendet sich danach selbst). */
    fun onServiceStartFailed(e: Exception) {
        scope.launch { appLogRepository.log(LogLevel.WARN, startFailureMessage(e)) }
    }

    private fun startFailureMessage(e: Exception): String =
        "Foreground service could not be started: ${e.javaClass.simpleName}: ${e.message ?: "-"} " +
            "(the connection stays up; without the service Android may stop the app in the background)"
}
