package de.adv990de.obd2.ui.dashboard

import android.bluetooth.BluetoothAdapter
import de.adv990de.obd2.ObdServiceController
import de.adv990de.obd2.R
import de.adv990de.obd2.bluetooth.BluetoothPermissionChecker
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.shouldAutoConnect
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.obd.connectedLogMessage
import de.adv990de.obd2.ui.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/** Anzahl der Wiederverbindungs-Versuche — fest, nur die Basis-Verzoegerung ist konfigurierbar
 *  (s. [reconnectDelays]). */
internal const val RECONNECT_ATTEMPT_COUNT = 5

/**
 * Wartezeiten der Wiederverbindungs-Versuche, in Millisekunden: verdoppelt sich je Versuch ab
 * [baseDelaySeconds] (Backlog-Cleanup, Sweep 2026-09-28/29 — vorher hartcodiert als
 * `listOf(3_000L, 6_000L, 12_000L, 24_000L, 48_000L)`). Der bisherige Default von 3s
 * (`AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS`) reproduziert exakt diese Werte.
 */
internal fun reconnectDelays(baseDelaySeconds: Int): List<Long> =
    List(RECONNECT_ATTEMPT_COUNT) { i -> baseDelaySeconds * 1_000L * (1L shl i) }

/**
 * Was der Koordinator dem ViewModel ueber den Verbindungszustand meldet. Bewusst Ereignisse und
 * kein Zustand: Der Koordinator beschreibt, was passiert ist; wie sich das auf die Oberflaeche
 * auswirkt, entscheidet allein das ViewModel.
 */
sealed interface ConnectionEvent {
    /** Ein Versuch laeuft. [attempt] ist 1-basiert; 0 bedeutet "Auto-Connect beim Start". */
    data class Attempting(val attempt: Int, val total: Int) : ConnectionEvent

    /** Verbindung steht. Der Messwert-Strom uebernimmt ab jetzt die Anzeige. */
    data object Connected : ConnectionEvent

    /** Endgueltig gescheitert — kein Geraet, Bluetooth aus, oder alle Versuche verbraucht. */
    data class Failed(val error: UiText) : ConnectionEvent

    /**
     * Der Nutzer hat getrennt, waehrend eine Wiederverbindung lief ("Trennen" in der Benachrichtigung,
     * in den Einstellungen, "Beenden"). Die Schleife hoert auf — ohne Fehler: Der Nutzer wollte
     * getrennt sein, das ist kein Ausfall.
     */
    data object Aborted : ConnectionEvent
}

/**
 * Haelt die Verbindung zum Adapter: Auto-Connect beim Start, Wiederverbindung mit wachsenden
 * Wartezeiten, Start und Stopp des Foreground Service, Protokollierung.
 *
 * Herausgeloest aus `DashboardViewModel`, das mit 427 Zeilen sieben Zustaendigkeiten trug. Der
 * Auslöser war messbar: Eine einzige Verhaltensaenderung am Messwert-Pfad liess 18 Tests fallen,
 * von denen keiner die Verbindung betraf. Beide Teile sind jetzt einzeln pruefbar.
 *
 * Die Klasse besitzt keinen eigenen Scope. Sie bekommt den des ViewModels in [start] und stirbt
 * damit automatisch mit ihm — ein eigener Scope waere eine zweite Lebensdauer, die jemand
 * aufraeumen muesste.
 */
class ConnectionCoordinator @Inject constructor(
    private val obdRepository: ObdRepository,
    private val appPreferences: AppPreferences,
    private val appLogRepository: AppLogRepository,
    private val bluetoothAdapter: BluetoothAdapter,
    private val serviceController: ObdServiceController,
    private val bluetoothPermission: BluetoothPermissionChecker,
) {

    // Getrennt vom Messwert-Strom: flatMapLatest dort wuerde die Schleife in dem Moment abbrechen,
    // in dem isConnectedFlow auf false geht — und das tut es, sobald livePids() bei Verbindungs-
    // verlust disconnect() ruft. Der Trigger ueberlebt das.
    //
    // `replay = 1` schliesst ein Zustellungsloch: Ein SharedFlow ohne Replay verwirft, was vor dem
    // ersten Sammler emittiert wird. Der Auto-Connect kann aber scheitern, bevor die Schleife im
    // selben Scope ueberhaupt zu sammeln begonnen hat — dann ginge die Aufforderung zur
    // Wiederverbindung verloren und die App bliebe stumm getrennt. Ein Sammler pro Instanz, also
    // gibt es auch keine verspaetete Doppelzustellung.
    //
    // Der Wert ist der Stand von [ObdRepository.userDisconnectCount] ZUM ZEITPUNKT der Aufforderung:
    // Trennt der Nutzer danach (auch noch bevor die Schleife die Aufforderung abgeholt hat), unterscheidet
    // sich der Stand — und die Runde wird verworfen. Eine Trennung VOR der Aufforderung unterdrueckt sie
    // dagegen nicht: ein spaeterer Verbindungsverlust soll wieder verbinden.
    private val trigger = MutableSharedFlow<Int>(replay = 1, extraBufferCapacity = 1)

    /**
     * Startet Auto-Connect und Wiederverbindungs-Schleife im uebergebenen Scope.
     *
     * @param onEvent wird aus den Coroutinen des Scopes gerufen. Ein Callback statt eines Flows,
     *   weil es hier keine Zustellungsluecke geben darf: Ein SharedFlow ohne Replay verwirft
     *   Ereignisse, die vor dem ersten Sammler entstehen, und der Auto-Connect feuert sofort.
     */
    fun start(scope: CoroutineScope, onEvent: (ConnectionEvent) -> Unit) {
        scope.launch { runReconnectLoop(onEvent) }
        scope.launch { autoConnect(onEvent) }
    }

    /**
     * Stoesst die Wiederverbindung an. Laeuft gerade eine Runde, verpufft der Aufruf **nicht**: hoechstens eine weitere Aufforderung bleibt im Puffer von [trigger]
     * und beginnt nach dem Ende der laufenden Runde eine neue (nach einem gescheiterten Durchgang also noch einmal bis zu fuenf Versuche; hat der Nutzer inzwischen
     * getrennt oder steht die Verbindung, endet sie sofort). Zwei Stellen koennen denselben Verlust melden (Abfrageschleife und Fehlerwache).
     */
    fun requestReconnect() {
        trigger.tryEmit(obdRepository.userDisconnectCount.value)
    }

    /** Hat der Nutzer seit [requestedAt] getrennt? */
    private fun userDisconnectedSince(requestedAt: Int): Boolean =
        obdRepository.userDisconnectCount.value != requestedAt

    /**
     * Ist das letzte verbundene Geraet die Demo? Die Demo ist eine Vorfuehrung: wird sie verloren (Watchdog, eingefrorene Werte), bleibt sie beendet — es gibt keinen Adapter, den man
     * wieder erreichen koennte, und eine Wiederverbindung wuerde sie (und ihren Dienst) gegen den Willen des Nutzers neu starten. Das Repository vergisst sie bei "Beenden" selbst
     * ([ObdRepository.disconnectByUser]); der Verlust laesst sie stehen, deshalb entscheidet der Koordinator VOR jedem Versuch.
     *
     * Meldet [ConnectionEvent.Aborted] (sauber getrennt, kein Fehler, kein Spinner): der Verlust hat die Oberflaeche schon auf "verbindet neu" gesetzt, und ohne ein
     * Ende bliebe sie dort stehen. Kein `Connected`, kein `Failed` — es gibt weder eine Verbindung noch einen Fehler.
     */
    private suspend fun demoEnded(onEvent: (ConnectionEvent) -> Unit): Boolean {
        // Eine stehende Verbindung ist nichts, was zu Ende gegangen waere: ein zweiter Ausloeser desselben Verlusts kann eintreffen, nachdem der Nutzer die Demo gestartet hat
        // — "Aborted" setzte die laufende Demo sonst auf "nicht verbunden" zurueck.
        if (obdRepository.isConnectedFlow.value) return false
        if (obdRepository.lastConnectedDevice.value?.type != BtType.DEMO) return false
        appLogRepository.log(LogLevel.INFO, "Demo ended, not reconnecting")
        onEvent(ConnectionEvent.Aborted)
        return true
    }

    private suspend fun abort(onEvent: (ConnectionEvent) -> Unit) {
        appLogRepository.log(LogLevel.INFO, "Reconnect cancelled: the user disconnected")
        onEvent(ConnectionEvent.Aborted)
    }

    // ── Auto-Connect ─────────────────────────────────────────────────────────
    // Feuert einmal beim Kaltstart: Gibt es ein gespeichertes Geraet und keine aktive Verbindung,
    // wird ohne Wartezeit verbunden. Scheitert das, uebernimmt die Wiederverbindungs-Schleife.
    private suspend fun autoConnect(onEvent: (ConnectionEvent) -> Unit) {
        if (obdRepository.isConnectedFlow.value) return
        val savedDevice = appPreferences.lastDevice.first() ?: return
        // Ohne Bluetooth-Berechtigung (frueher abgelehnt, nie gefragt: die App laeuft auch so) tut der Auto-Connect nichts: kein Versuch, kein Fehler, kein Band, kein Dialog.
        // Gefragt wird dort, wo der Nutzer verbindet (Einstellungen → Verbindung); danach gilt wieder alles wie gehabt.
        if (!shouldAutoConnect(bluetoothPermission.hasBluetoothPermission(), savedDevice)) {
            appLogRepository.log(LogLevel.INFO, "Not auto-connecting to ${savedDevice.name}: Bluetooth permission missing")
            return
        }
        onEvent(ConnectionEvent.Attempting(attempt = 0, total = RECONNECT_ATTEMPT_COUNT))
        appLogRepository.log(LogLevel.INFO, "Connecting to ${savedDevice.name}…")
        // "Trennen" waehrend des Aufbaus schliesst die entstehende Verbindung (ObdRepository.disconnectByUser): der Versuch scheitert dann oder wird gerade noch
        // fertig. Beides ist der Wunsch des Nutzers, kein Verbindungsfehler — wie in der Schleife unten: weder Wiederverbindung noch Dienst-Start noch Connected.
        val disconnectsAtStart = obdRepository.userDisconnectCount.value
        obdRepository.setReconnecting(true)
        try {
            // Nicht connect(): Der Nutzer koennte in den ersten Sekunden selbst verbunden haben, und der
            // Auto-Connect darf diese Verbindung nicht ersetzen (die Entscheidung faellt im Repository
            // unter dem Lock, s. ObdRepository.connectIfDisconnected).
            obdRepository.connectIfDisconnected(savedDevice)
            if (userDisconnectedSince(disconnectsAtStart)) {
                abort(onEvent)
                return
            }
            appLogRepository.log(LogLevel.INFO, connectedLogMessage(savedDevice.name, obdRepository.adapterInit))
            // Eine Demo bekommt nie einen Vordergrunddienst (sie ist keine Aufzeichnung und haelt den Prozess nicht).
            if (!obdRepository.isDemo) serviceController.start()
            onEvent(ConnectionEvent.Connected)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (userDisconnectedSince(disconnectsAtStart)) {
                abort(onEvent)
                return
            }
            appLogRepository.log(LogLevel.ERROR, "Connection error: ${e.message ?: e.javaClass.simpleName}")
            requestReconnect()
        } finally {
            // Auch bei Abbruch und Ausnahme: ein haengengebliebenes "verbindet" sperrte die Oberflaeche fuer immer.
            obdRepository.setReconnecting(false)
        }
    }

    // ── Wiederverbindung ─────────────────────────────────────────────────────
    // Die Pruefung "schon verbunden?" nach dem delay() ist nur ein billiger Vorab-Test. Massgeblich ist
    // die im Repository unter dem Lock (ObdRepository.reconnect()/connectIfDisconnected()): Eine manuelle
    // Verbindung, die waehrend eines laufenden Versuchs fertig wird, wird dort nicht mehr ersetzt.
    //
    // Der Nutzer-Wunsch "getrennt" beendet die Schleife (ObdRepository.userDisconnectCount): in der
    // Wartezeit sofort, vor jedem Versuch, und nach einem Versuch, der waehrenddessen fertig wurde — dann
    // weder Dienst-Start noch "Connected".
    private suspend fun runReconnectLoop(onEvent: (ConnectionEvent) -> Unit) {
        trigger.collect { requestedAt ->
            if (userDisconnectedSince(requestedAt)) {
                abort(onEvent)
                return@collect
            }
            if (demoEnded(onEvent)) return@collect
            // Das Repository erfaehrt von der laufenden Runde ([ObdRepository.reconnecting]): angemeldet vor dem ersten Versuch, abgemeldet in JEDEM Fall am Ende.
            obdRepository.setReconnecting(true)
            try {
                reconnectRound(requestedAt, onEvent)
            } finally {
                obdRepository.setReconnecting(false)
            }
        }
    }

    /** Eine Runde der Wiederverbindung: bis zu [RECONNECT_ATTEMPT_COUNT] Versuche (s. [runReconnectLoop]). */
    private suspend fun reconnectRound(requestedAt: Int, onEvent: (ConnectionEvent) -> Unit) {
        // Beim Kaltstart ist das Geraet im Speicher null — dann aus dem DataStore. Einmal vor
        // der Schleife gelesen: Die Adresse aendert sich zwischen Versuchen nicht.
        val inMemoryDevice = obdRepository.lastConnectedDevice.value
        val coldLaunchDevice = if (inMemoryDevice != null) null else appPreferences.lastDevice.first()
        if (inMemoryDevice == null && coldLaunchDevice == null) {
            // Kein Geraet bekannt — sofort abbrechen statt 93 Sekunden lang ins Leere zu warten.
            appLogRepository.log(LogLevel.WARN, "No device configured")
            fail(onEvent, R.string.err_no_device)
            return
        }

        // Ohne Bluetooth-Berechtigung gibt es nichts wiederzuverbinden (sie kann nur fehlen, wenn sie nie erteilt wurde: ein Entzug beendet den Prozess). Weder ein Versuch noch ein
        // Fehler: die Runde endet sauber ("getrennt"), damit die Oberflaeche nicht bei "verbindet neu" stehen bleibt. Simulator und Demo brauchen die Berechtigung nicht.
        if (!shouldAutoConnect(bluetoothPermission.hasBluetoothPermission(), inMemoryDevice ?: coldLaunchDevice)) {
            appLogRepository.log(LogLevel.INFO, "Not reconnecting: Bluetooth permission missing")
            onEvent(ConnectionEvent.Aborted)
            return
        }

        // Einmal vor der Schleife gelesen, wie coldLaunchDevice oben: die Basis-Verzoegerung
        // aendert sich zwischen Versuchen derselben Reconnect-Runde nicht.
        val baseDelaySeconds = appPreferences.reconnectBaseDelaySeconds.first()
        for ((attempt, delayMs) in reconnectDelays(baseDelaySeconds).withIndex()) {
            // Der Nutzer koennte inzwischen manuell verbunden haben.
            if (obdRepository.isConnectedFlow.value) return
            if (userDisconnectedSince(requestedAt)) {
                abort(onEvent)
                return
            }
            onEvent(ConnectionEvent.Attempting(attempt + 1, RECONNECT_ATTEMPT_COUNT))
            appLogRepository.log(LogLevel.INFO, "Reconnect attempt ${attempt + 1}/$RECONNECT_ATTEMPT_COUNT")
            // Die Wartezeit endet vorzeitig, sobald der Nutzer trennt (StateFlow: kein Zustellungsloch).
            val interrupted = withTimeoutOrNull(delayMs) {
                obdRepository.userDisconnectCount.first { it != requestedAt }
            } != null
            if (interrupted) {
                abort(onEvent)
                return
            }
            if (!bluetoothAdapter.isEnabled) {
                appLogRepository.log(LogLevel.WARN, "Bluetooth disabled")
                fail(onEvent, R.string.obd_err_bluetooth_disabled)
                return
            }
            // Zweite Pruefung: Der Nutzer koennte waehrend der Wartezeit verbunden haben.
            if (obdRepository.isConnectedFlow.value) return
            // Und die Demo koennte waehrenddessen das letzte Geraet geworden sein (der Nutzer startet sie): sie wird nie neu verbunden.
            if (demoEnded(onEvent)) return
            try {
                if (inMemoryDevice != null) {
                    obdRepository.reconnect()
                } else {
                    obdRepository.connectIfDisconnected(coldLaunchDevice!!)  // oben auf non-null geprueft
                }
                if (userDisconnectedSince(requestedAt)) {
                    // Der Versuch ist waehrend des "Trennen" fertig geworden; dessen Trennung folgt
                    // gleich (sie wartet auf denselben Lock). Weder Dienst starten noch Connected melden.
                    abort(onEvent)
                    return
                }
                // reconnect() kehrt auch zurueck, ohne etwas zu bauen (die Demo; eine in der Zwischenzeit fertige Verbindung): nur eine STEHENDE Verbindung ist ein Erfolg —
                // sonst loggte der Koordinator "verbunden", startete den Dienst und meldete Connected fuer eine Verbindung, die es nicht gibt.
                if (inMemoryDevice != null) check(obdRepository.isConnectedFlow.value) { "reconnect returned without a connection" }
                val name = inMemoryDevice?.name ?: coldLaunchDevice?.name ?: "device"
                appLogRepository.log(LogLevel.INFO, connectedLogMessage(name, obdRepository.adapterInit))
                // Eine Demo bekommt nie einen Vordergrunddienst (s. [autoConnect]).
                if (!obdRepository.isDemo) serviceController.start()
                onEvent(ConnectionEvent.Connected)
                return  // isConnectedFlow wird true → der Messwert-Strom startet neu
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                // Naechster Versuch. Die Oberflaeche zeigt nur das Endergebnis; der Grund jedes
                // gescheiterten Versuchs steht im App-Log.
                appLogRepository.log(
                    LogLevel.WARN,
                    "Reconnect attempt ${attempt + 1}/$RECONNECT_ATTEMPT_COUNT failed: ${e.message ?: e.javaClass.simpleName}"
                )
            }
        }
        appLogRepository.log(LogLevel.ERROR, "Connection failed after $RECONNECT_ATTEMPT_COUNT attempts")
        fail(onEvent, R.string.err_reconnect_fail)
    }

    /**
     * Die Sitzung ist an einem **unerwarteten** Fehler gescheitert ([SessionEvent.Failed], ein Netz fuer Programmfehler): die Abfrage ist beendet, aber der Link stand weiter, und
     * der Dienst haette "zeichnet auf" gemeldet, obwohl nichts mehr liest. Hier wird der Zustand ehrlich: trennen und den Dienst-Bedarf der OBD-Sitzung beenden (eine laufende
     * Streckenaufzeichnung haelt ihn weiter). **Kein Neuverbinden** — der Koordinator bekommt kein Signal, und die Trennung zaehlt nicht als Nutzer-Trennen. Ein
     * deterministischer Fehler liefe sonst in eine Schleife aus Verbinden und Scheitern (jede Runde eine neue Fahrt). Den Fehlertext zeigt das Dashboard weiter an
     * (`afterIdle` laesst einen Fehler stehen). Laeuft unabbrechbar zu Ende (das ViewModel kann schon enden) und wirft nie: ein Fehler steht im App-Log.
     */
    suspend fun endSessionAfterFailure() {
        withContext(NonCancellable) {
            try {
                appLogRepository.log(LogLevel.INFO, "Session failed unexpectedly: disconnecting the adapter and stopping the service, not reconnecting")
                obdRepository.disconnect()
            } catch (e: Exception) {
                appLogRepository.log(LogLevel.WARN, "Disconnecting after a failed session failed: ${e.javaClass.simpleName}: ${e.message ?: "-"}")
            }
            try {
                serviceController.stop()
            } catch (e: Exception) {
                appLogRepository.log(LogLevel.WARN, "Stopping the service after a failed session failed: ${e.javaClass.simpleName}: ${e.message ?: "-"}")
            }
        }
    }

    /**
     * Beendet die Sitzung auf Wunsch des Nutzers (Band "Demo beenden", s. [DashboardViewModel.endDemoByUser]): als Nutzer-Trennung (keine Wiederverbindung) samt Dienst-Bedarf der OBD-Sitzung — wie "Beenden". Wirft nie.
     */
    suspend fun endDemoByUser() {
        serviceController.endSessionSafely() // schreibt die Zeile "Demo ended" (ObdServiceController.endSession)
    }

    private suspend fun fail(onEvent: (ConnectionEvent) -> Unit, messageRes: Int) {
        onEvent(ConnectionEvent.Failed(UiText.StringResource(messageRes)))
        serviceController.stop()
    }
}
