package de.adv990de.obd2.ui.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.adv990de.obd2.ObdServiceController
import de.adv990de.obd2.bluetooth.BluetoothDeviceScanner
import de.adv990de.obd2.bluetooth.BluetoothException
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.obd.ObdErrorMapper
import de.adv990de.obd2.obd.connectedLogMessage
import de.adv990de.obd2.ui.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val bondedDevices: List<ScannedDevice> = emptyList(),
    val isConnecting: Boolean = false,
    val connectedDevice: String? = null,
    val connectedDeviceAddress: String? = null,
    val lastDeviceAddress: String? = null,
    // Kept in sync with lastDevice flow so the auto-reconnect path can read the device name
    // from state without an extra DataStore I/O round-trip.
    val lastDeviceName: String? = null,
    /** Why connecting or listing devices failed — localized for known causes, never empty. */
    val error: UiText? = null,
    /** Eine Verbindung steht (vom Repository gemeldet, auch wenn sie nicht von dieser Seite kam). */
    val isConnected: Boolean = false,
    /** Eine Wiederverbindung laeuft ([ObdRepository.reconnecting]). */
    val isReconnecting: Boolean = false,
    /** Die stehende Verbindung ist die Demo ([ObdRepository.isDemo]). */
    val demoActive: Boolean = false,
) {
    /**
     * Warum der Einstieg "Demo" gerade aus ist (`null` = die Demo laesst sich starten). Laeuft die Demo schon, gibt es nichts zu blockieren (die Zeile bietet dann "Demo beenden").
     * Abgeleitet, nie gespeichert: es kann dem Zustand nicht widersprechen.
     */
    val demoBlock: DemoBlock? get() = if (demoActive) null else demoStartBlockedReason(isConnected, isConnecting, isReconnecting)
}

private const val TAG = "SettingsViewModel"

/** Der Zustand, in dem die Demo als verbunden gilt: ihr Name und ihre Adresse ("DEMO"), nie die des letzten echten Adapters. */
private fun SettingsUiState.withDemoConnected(): SettingsUiState =
    copy(connectedDevice = DEMO_DEVICE_NAME, connectedDeviceAddress = ScannedDevice.demo(DEMO_DEVICE_NAME).address)

/** Der Name der Demo-Verbindung (fuers App-Log und `connectedDevice`); die Zeile in den Einstellungen zeigt den uebersetzten Text `demo_device_name`. */
internal const val DEMO_DEVICE_NAME = "Demo"

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val scanner: BluetoothDeviceScanner,
    private val obdRepository: ObdRepository,
    private val appPreferences: AppPreferences,
    private val appLogRepository: AppLogRepository,
    private val serviceController: ObdServiceController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    val showAllBtDevices: StateFlow<Boolean> = appPreferences.showAllBtDevices
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun toggleShowAllBtDevices() {
        viewModelScope.launch { appPreferences.setShowAllBtDevices(!showAllBtDevices.value) }
    }

    val obdWatchdogTimeoutSeconds: StateFlow<Int> = appPreferences.obdWatchdogTimeoutSeconds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)

    fun setObdWatchdogTimeoutSeconds(value: Int) {
        viewModelScope.launch { appPreferences.setObdWatchdogTimeoutSeconds(value) }
    }

    val reconnectBaseDelaySeconds: StateFlow<Int> = appPreferences.reconnectBaseDelaySeconds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)

    fun setReconnectBaseDelaySeconds(value: Int) {
        viewModelScope.launch { appPreferences.setReconnectBaseDelaySeconds(value) }
    }

    /**
     * Ob der angezeigte [SettingsUiState.error] vom Laden der Geraeteliste stammt (statt von einem Verbindungsversuch).
     * Ein Fehler gilt nur, solange seine Ursache besteht: der Listenfehler endet mit dem naechsten erfolgreichen Laden
     * (die Berechtigung wurde inzwischen erteilt), der Verbindungsfehler mit der naechsten Verbindung — keiner raeumt den anderen ab.
     */
    private var errorFromDeviceList = false

    init {
        viewModelScope.launch {
            appPreferences.lastDevice.collect { device ->
                // Keep lastDeviceName in sync so the isConnectedFlow collector (below) can
                // read the device name from state without a DataStore first() round-trip.
                _uiState.value = _uiState.value.copy(
                    lastDeviceAddress = device?.address,
                    lastDeviceName = device?.name
                )
                // Backfill: if the auto-reconnect path already established a connection while
                // DataStore was still loading (isConnectedFlow emitted true before this collector
                // had its first emission), connectedDevice is null. Set it now.
                if (obdRepository.isConnectedFlow.value
                        && !_uiState.value.isConnecting
                        && _uiState.value.connectedDevice == null) {
                    // Eine Demo ist nie das letzte echte Geraet: sie darf dessen Zeile nicht als verbunden markieren.
                    _uiState.value = if (obdRepository.isDemo) _uiState.value.withDemoConnected()
                    else _uiState.value.copy(connectedDevice = device?.name, connectedDeviceAddress = device?.address)
                }
            }
        }
        viewModelScope.launch {
            obdRepository.reconnecting.collect { active ->
                _uiState.value = _uiState.value.copy(isReconnecting = active)
            }
        }
        viewModelScope.launch {
            obdRepository.isConnectedFlow.collect { connected ->
                // `isDemo` ist beim ersten "verbunden" schon richtig (die Zuweisungen in `connectLocked` sind so geordnet).
                _uiState.value = _uiState.value.copy(isConnected = connected, demoActive = connected && obdRepository.isDemo)
                if (connected) {
                    if (!_uiState.value.isConnecting) {
                        // Auto-reconnect path: connect() in this VM did not run, so connectedDevice
                        // was not set directly. Use the name already in state (populated by the
                        // lastDevice collector above) to avoid an extra DataStore I/O call.
                        // Eine Demo, die nicht von diesem ViewModel kam (Willkommensbildschirm, neu erzeugtes ViewModel), ist NICHT das letzte echte Geraet.
                        _uiState.value = if (obdRepository.isDemo) _uiState.value.withDemoConnected()
                        else _uiState.value.copy(
                            connectedDevice = _uiState.value.lastDeviceName,
                            connectedDeviceAddress = _uiState.value.lastDeviceAddress
                        )
                    }
                    // Manual connect path: isConnecting=true is set synchronously before
                    // obdRepository.connect() is called (same coroutine), so this collector
                    // observes isConnecting=true and skips the DataStore read. connect() then
                    // sets connectedDevice directly after returning. The SettingsViewModelTest
                    // verifies this ordering assumption via yield() inside the mock.

                    // The connection stands — by whatever path (this screen, the dashboard's reconnect). A "connect
                    // failed" message from an earlier attempt would now contradict the screen. A device-list error
                    // (missing Bluetooth permission) is a different cause and stays until the list loads again.
                    if (!errorFromDeviceList && _uiState.value.error != null) {
                        _uiState.value = _uiState.value.copy(error = null)
                    }
                } else {
                    _uiState.value = _uiState.value.copy(connectedDevice = null, connectedDeviceAddress = null)
                }
            }
        }
    }

    /**
     * Liest die gekoppelten Geraete. Ohne Bluetooth-Berechtigung ([bluetoothGranted] falsch) wird der Scanner GAR NICHT gefragt: die Liste ist leer und es entsteht kein Fehler — die App ist
     * ohne die Berechtigung benutzbar, die Zeile "Berechtigung erteilen" in Verbindung traegt die Botschaft (ein Fehlertext obendrauf sagte sie doppelt, und "Verbindung fehlgeschlagen" in der
     * Kategorieliste waere fuer jeden neuen Nutzer der Normalzustand). Ein Geraetelisten-Fehler aus einem frueheren Lesen verschwindet damit ebenfalls (seine Ursache wird vom Hinweis uebernommen).
     * Der Zweig weiter unten bleibt fuer das Rennen, dass die Berechtigung erst nach dieser Pruefung wegfaellt.
     */
    fun loadDevices(bluetoothGranted: Boolean = true) {
        if (!bluetoothGranted) {
            val clearError = errorFromDeviceList
            errorFromDeviceList = false
            _uiState.value = _uiState.value.copy(bondedDevices = emptyList(), error = if (clearError) null else _uiState.value.error)
            return
        }
        // Die Bluetooth-Berechtigung kann ab Android 12 auch nach der Anfrage wegfallen.
        // Dann bleibt die Geraeteliste leer statt die App mit einer SecurityException zu beenden.
        var failed = false
        val devices = try {
            scanner.bondedDevices(showAllBtDevices.value)
        } catch (e: BluetoothException.PermissionDenied) {
            failed = true
            _uiState.value = _uiState.value.copy(error = ObdErrorMapper.toUiText(e))
            emptyList()
        } catch (e: SecurityException) {
            failed = true
            _uiState.value = _uiState.value.copy(error = ObdErrorMapper.toUiText(e))
            emptyList()
        }
        if (failed) errorFromDeviceList = true
        _uiState.value = if (!failed && errorFromDeviceList) {
            errorFromDeviceList = false
            _uiState.value.copy(bondedDevices = devices, error = null)
        } else {
            _uiState.value.copy(bondedDevices = devices)
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            // Derselbe Weg wie das Band "Demo beenden" (ConnectionCoordinator.endDemoByUser): Trennen als Nutzer-Wunsch und Dienst-Bedarf aus, ein Fehler steht im App-Log
            // (eine beendete Demo schreibt "Demo ended" in ObdServiceController.endSession).
            serviceController.endSessionSafely()
        }
    }

    /**
     * "Demo beenden" in den Einstellungen: wie das Band im Dashboard nur, solange die stehende Verbindung wirklich die Demo ist ([ObdRepository.isDemo]). Steht inzwischen ein echter
     * Adapter (die Zeile wechselt erst mit dem naechsten Zustand der Oberflaeche), tut der Tipp nichts — er trennt nie ein echtes Fahrzeug. Die Entscheidung faellt hier, nicht in der Zeile.
     */
    fun endDemo() {
        if (!obdRepository.isDemo) return
        disconnect()
    }

    /**
     * Startet die Demo (simulierte Werte ohne Adapter, Einstieg "Demo" in Verbindung und der Willkommensbildschirm). Nur bei freiem Zustand ([demoStartBlockedReason]): steht eine
     * Verbindung, laeuft ein Versuch oder eine Wiederverbindung, passiert nichts — ein echtes Fahrzeug wird nie getrennt. Die Entscheidung faellt hier noch einmal (die Oberflaeche
     * sperrt den Eintrag ohnehin) und im Repository unter dem Lock ([ObdRepository.connectIfDisconnected]).
     */
    fun startDemo(name: String = DEMO_DEVICE_NAME) = connect(ScannedDevice.demo(name))

    fun connect(device: ScannedDevice) {
        viewModelScope.launch {
            if (device.type == BtType.DEMO) {
                connectDemo(device)
                return@launch
            }
            errorFromDeviceList = false // the attempt replaces whatever was shown
            _uiState.value = _uiState.value.copy(isConnecting = true, error = null)
            appLogRepository.log(LogLevel.INFO, "Connecting to ${device.name}…")
            try {
                // Ein echter Adapter beendet eine laufende Demo zuerst: sauber getrennt (Leerlauf, keine Wiederverbindung, Dienst-Bedarf aus), danach beginnt eine neue Sitzung
                // mit isDemo = false. Nie "umschalten": eine Sitzung, die als Demo begann, schriebe sonst nichts auf und eine echte, die als echte begann, die Demo.
                // (Der Fortschrittsbalken steht ab dem Tipp, auch waehrend die Demo endet: fuer den Nutzer ist das ein einziger Verbindungsvorgang, und isConnecting sperrt weitere Tipps.)
                if (obdRepository.isDemo) {
                    appLogRepository.log(LogLevel.INFO, "Demo ended: connecting to ${device.name}")
                    serviceController.endSession()
                }
                obdRepository.connect(device)
                try { appPreferences.persistDevice(device) } catch (e: Exception) {
                    Log.w(TAG, "persistDevice failed — last-device highlight and auto-reconnect will not work", e)
                }
                appLogRepository.log(LogLevel.INFO, connectedLogMessage(device.name, obdRepository.adapterInit))
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    connectedDevice = device.name,
                    connectedDeviceAddress = device.address,
                    error = null
                )
                // Dieselbe Entscheidung (Dienst-Typ, abgelehnter Start) wie im ConnectionCoordinator — eine Stelle:
                // ObdServiceController.start() wirft nicht, auch wenn Android den Dienst ablehnt (B4).
                serviceController.start()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                appLogRepository.log(LogLevel.ERROR, "Connection error: ${e.message ?: e.javaClass.simpleName}")
                _uiState.value = _uiState.value.copy(isConnecting = false, error = ObdErrorMapper.toUiText(e))
            }
        }
    }

    /**
     * Der Weg der Demo: kein Vordergrunddienst, nichts wird als letztes Geraet gemerkt, kein Fehler der Geraeteliste wird abgeraeumt. Verbunden wird mit
     * [ObdRepository.connectIfDisconnected]: die Entscheidung "steht schon etwas?" faellt im Repository unter dem Lock, eine echte Verbindung, die zwischen der Pruefung hier und dem
     * Aufbau zustande kommt, wird nie ersetzt (ein Wechsel echter Adapter -> Demo ohne Leerlauf dazwischen kann so nicht entstehen).
     */
    private suspend fun connectDemo(device: ScannedDevice) {
        val state = _uiState.value
        if (state.demoActive) return
        val block = demoStartBlockedReason(obdRepository.isConnectedFlow.value, state.isConnecting, obdRepository.reconnecting.value)
        if (block != null) {
            appLogRepository.log(LogLevel.INFO, "Demo not started: $block")
            return
        }
        _uiState.value = _uiState.value.copy(isConnecting = true)
        try {
            obdRepository.connectIfDisconnected(device)
            if (!obdRepository.isDemo) {
                // Zwischen Pruefung und Aufbau hat jemand verbunden: das gilt, die Demo beginnt nicht.
                appLogRepository.log(LogLevel.INFO, "Demo not started: another connection stands")
                _uiState.value = _uiState.value.copy(isConnecting = false)
                return
            }
            appLogRepository.log(LogLevel.INFO, "Demo started")
            _uiState.value = _uiState.value.copy(
                isConnecting = false,
                demoActive = true,
                connectedDevice = device.name,
                connectedDeviceAddress = device.address,
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            appLogRepository.log(LogLevel.ERROR, "Demo could not be started: ${e.message ?: e.javaClass.simpleName}")
            _uiState.value = _uiState.value.copy(isConnecting = false, error = ObdErrorMapper.toUiText(e))
        }
    }
}
