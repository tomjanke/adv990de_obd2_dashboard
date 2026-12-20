package de.adv990de.obd2.ui.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import de.adv990de.obd2.BuildConfig
import de.adv990de.obd2.R
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.location.LocationPermissions
import android.os.Build
import de.adv990de.obd2.ui.navigation.Screen
import de.adv990de.obd2.ui.navigation.openSubPage
import de.adv990de.obd2.ui.permission.BluetoothPermissionState
import de.adv990de.obd2.ui.permission.NotificationPromptMemory
import de.adv990de.obd2.ui.permission.PermissionRequester
import de.adv990de.obd2.ui.permission.openAppSettings
import de.adv990de.obd2.ui.permission.handleReminderSwitch
import de.adv990de.obd2.ui.permission.notificationPermissionGranted
import de.adv990de.obd2.ui.permission.optionalPermissions
import de.adv990de.obd2.ui.permission.rememberBluetoothPermissionState
import de.adv990de.obd2.ui.permission.rememberPermissionRequester
import de.adv990de.obd2.ui.permission.requestBluetooth
import de.adv990de.obd2.ui.permission.shouldAskNotifications
import de.adv990de.obd2.ui.permission.rememberLocationPermissionState
import de.adv990de.obd2.ui.permission.rememberNotificationsEnabled
import de.adv990de.obd2.ui.DriveStateViewModel

/**
 * The settings page: ViewModels, permission launchers and the two permission effects live here; layout, state and the category list are in [SettingsHost].
 * [initialCategory] opens that category (wide layout: selected; compact: its detail) — for tests and later entry points; [layoutOverride], [bluetoothState] and
 * [permissionRequester] are for tests only (production: null). A revoked permission ends the test process and the system dialog cannot be driven, so tests hand in a state and a requester.
 */
@Composable
internal fun SettingsScreen(
    navController: NavController,
    initialCategory: SettingsCategory? = null,
    vm: SettingsViewModel = hiltViewModel(),
    recordingVm: RecordingSettingsViewModel = hiltViewModel(),
    driveVm: DriveStateViewModel = hiltViewModel(),
    displayVm: DisplaySettingsViewModel = hiltViewModel(),
    crashVm: CrashReportingSettingsViewModel = hiltViewModel(),
    fuelVm: FuelSettingsViewModel = hiltViewModel(),
    alarmVm: AlarmSettingsViewModel = hiltViewModel(),
    reminderVm: MaintenanceReminderSettingsViewModel = hiltViewModel(),
    layoutOverride: SettingsLayout? = null,
    bluetoothState: BluetoothPermissionState? = null,
    permissionRequester: PermissionRequester? = null,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val logOnlyDtc by recordingVm.logOnlyDtc.collectAsStateWithLifecycle()
    val fuelRangeFullKm by fuelVm.rangeFullKm.collectAsStateWithLifecycle()
    val fuelLearned by fuelVm.learned.collectAsStateWithLifecycle()
    val fuelCapacityDl by fuelVm.tankCapacityDl.collectAsStateWithLifecycle()
    val fuelReserveKm by fuelVm.reserveKm.collectAsStateWithLifecycle()
    val alarmSettings by alarmVm.settings.collectAsStateWithLifecycle()
    val maintenanceRemindersEnabled by reminderVm.enabled.collectAsStateWithLifecycle()
    val hideNavOnDrive by driveVm.hideNavOnDrive.collectAsStateWithLifecycle()
    val useGpsSpeed by displayVm.useGpsSpeed.collectAsStateWithLifecycle()
    val weatherLocationPrompted by displayVm.weatherLocationPrompted.collectAsStateWithLifecycle()

    // Die Standortberechtigung wird erst angefragt, wenn der Nutzer GPS-Geschwindigkeit oder das
    // Ausblenden des Hauptmenues (dort fuer die Aussentemperatur) einschaltet — nicht beim Start
    // der App. Nur beim GPS-Schalter entscheidet die Antwort ueber den Schalter: verweigert, bleibt
    // er aus.
    val context = LocalContext.current

    // Der Stand der Standortberechtigung (liest bei jedem ON_RESUME neu: sie kann in den Systemeinstellungen
    // geaendert werden) und die Antwort auf die letzte GPS-Anfrage — beides speist die Hinweiszeilen (B10, B21).
    val locationPermission = rememberLocationPermissionState()
    // Benachrichtigungen koennen ebenso ausserhalb der App geaendert werden: auch dieser Stand wird bei jedem ON_RESUME neu gelesen (Hinweis der Gruppe "Alarme").
    val notificationsEnabled = rememberNotificationsEnabled()
    var gpsRequestDenied by rememberSaveable { mutableStateOf(false) }
    // Bluetooth wird hier gefragt, wo ein Adapter gebraucht wird (kein globales Tor mehr); die Benachrichtigungen mit der ersten Frage nach Bluetooth und beim Einschalten der Wartungserinnerung.
    val bluetoothPermission = bluetoothState ?: rememberBluetoothPermissionState()
    val requester = permissionRequester ?: rememberPermissionRequester()
    // Kein Einstellungs-Handler (exotisches OEM-Image): der Hinweistext bleibt stehen (s. openAppSettings).
    val openAppSettings: () -> Unit = { context.openAppSettings() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        displayVm.setUseGpsSpeed(granted)
        // Ohne genauen Standort ("Ungefaehr" oder "Ablehnen" im System-Dialog) bleibt der Schalter aus — die
        // Hinweiszeile sagt dann, warum (B21).
        gpsRequestDenied = !granted
        locationPermission.refresh()
    }

    // Ergebnis wird bewusst nicht ausgewertet: hideNavOnDrive folgt immer dem Schalter; ohne die Berechtigung
    // fehlt nur die Aussentemperatur in der Zeile. FINE und COARSE zusammen: ab Android 12 waehlt der Nutzer "Genau" oder "Ungefaehr", beides
    // genuegt fuers Wetter. Ausgeloest nur von LaunchedEffect(hideNavOnDrive) weiter unten (Toggle UND Catch-up).
    val weatherLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { locationPermission.refresh() }

    // Wie der useGpsSpeed-Effect oben: holt Nutzer nach, deren hideNavOnDrive-Schalter aus einer frueheren Version schon an ist (der Wert kommt
    // asynchron aus dem DataStore, der Effect laeuft erneut, sobald er eintrifft). Einziger Aufrufpunkt dieser Anfrage — der Switch ruft
    // weatherLocationLauncher nicht direkt, sonst loeste ein Toggle sie zusammen mit diesem Effect doppelt aus. weatherLocationPrompted (seit
    // 2026-09-27) ist der Einmal-Guard: ohne ihn fragte der Effect bei JEDEM Settings-Besuch und jeder Rotation erneut (Check-and-set wie oben).
    LaunchedEffect(hideNavOnDrive) {
        if (shouldRequestLocationForWeather(
                alreadyPrompted = weatherLocationPrompted,
                turningOn = hideNavOnDrive,
                fineGranted = LocationPermissions.hasFineLocation(context),
                coarseGranted = LocationPermissions.hasCoarseLocation(context),
            )
        ) {
            displayVm.setWeatherLocationPrompted(true)
            weatherLocationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }
    val useImperial by displayVm.useImperial.collectAsStateWithLifecycle()
    val theme by displayVm.theme.collectAsStateWithLifecycle()
    val dimInDark by displayVm.dimInDark.collectAsStateWithLifecycle()
    val trackMapsEnabled by displayVm.trackMapsEnabled.collectAsStateWithLifecycle()
    val roadbookEnabled by displayVm.roadbookEnabled.collectAsStateWithLifecycle()
    val roadbookSensitivity by displayVm.roadbookSensitivity.collectAsStateWithLifecycle()
    val showAllBtDevices by vm.showAllBtDevices.collectAsStateWithLifecycle()
    // Ohne Berechtigung wird nicht gelesen (leere Liste, kein Fehler: die Zeile "Berechtigung erteilen" sagt es); nach einer Erteilung laedt der Effekt neu.
    LaunchedEffect(showAllBtDevices, bluetoothPermission.granted) { vm.loadDevices(bluetoothPermission.granted) }
    val rpmBlinkThreshold by displayVm.rpmBlinkThreshold.collectAsStateWithLifecycle()
    val rpmDynamicThreshold by displayVm.rpmDynamicThreshold.collectAsStateWithLifecycle()
    val watchdogTimeoutSeconds by vm.obdWatchdogTimeoutSeconds.collectAsStateWithLifecycle()
    val reconnectBaseDelaySeconds by vm.reconnectBaseDelaySeconds.collectAsStateWithLifecycle()

    // Die Zeilen je Kategorie (jede Zeile hat ihre Id, ihre Trennlinie und ihre Test-Tags).
    val onGpsSpeedChange: (Boolean) -> Unit = { wanted ->
        gpsRequestDenied = false
        val granted = LocationPermissions.hasFineLocation(context)
        when (determineGpsSpeedSwitchAction(wanted, granted)) {
            GpsSpeedSwitchAction.SET_OFF -> displayVm.setUseGpsSpeed(false)
            GpsSpeedSwitchAction.SET_ON -> displayVm.setUseGpsSpeed(true)
            GpsSpeedSwitchAction.REQUEST_PERMISSION -> locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }
    // Das erste Tippen auf ein Geraet fragt, was fehlt (Bluetooth, einmal je Prozess die Benachrichtigungen) und verbindet erst danach; ist alles da, verbindet es sofort.
    val connectDevice: (ScannedDevice) -> Unit = { device ->
        val askNotifications = shouldAskNotifications(Build.VERSION.SDK_INT, notificationPermissionGranted(context), NotificationPromptMemory.askedThisProcess)
        if (bluetoothPermission.granted && !askNotifications) {
            vm.connect(device)
        } else {
            requester.requestBluetooth(bluetoothPermission) { vm.connect(device) }
        }
    }
    val connectionList = connectionRows(
        state, vm, showAllBtDevices, watchdogTimeoutSeconds, reconnectBaseDelaySeconds,
        bluetoothPermission = bluetoothPermission,
        onGrantBluetooth = { requester.requestBluetooth(bluetoothPermission) },
        onOpenAppSettings = openAppSettings,
        onConnect = connectDevice,
        onOpenPairingHelp = { navController.openSubPage(Screen.PairingHelp.route) },
    )
    val displayList = displayRows(
        state = DisplaySettingsState(
            theme = theme,
            useImperial = useImperial,
            dimInDark = dimInDark,
            trackMapsEnabled = trackMapsEnabled,
            roadbookEnabled = roadbookEnabled,
            roadbookSensitivity = roadbookSensitivity,
            hideNavOnDrive = hideNavOnDrive,
            // Die Berechtigung wird nur EINMAL angefragt; wer "Nicht erlauben" waehlte, sah nie, warum die Aussentemperatur fehlt (B21).
            showWeatherPermissionHint = weatherPermissionHint(hideNavOnDrive, locationPermission.fine, locationPermission.coarse),
            useGpsSpeed = useGpsSpeed,
            // Schalter AN, Berechtigung weg oder die Anfrage ohne genauen Standort beantwortet: GPS liefert still nichts — der Hinweis sagt es (B10, B21).
            showGpsPermissionHint = gpsSpeedPermissionHint(useGpsSpeed, locationPermission.fine, gpsRequestDenied),
            rpmBlinkThreshold = rpmBlinkThreshold,
            rpmDynamicThreshold = rpmDynamicThreshold,
        ),
        displayVm = displayVm,
        driveVm = driveVm,
        navController = navController,
        onGpsSpeedChange = onGpsSpeedChange,
        onOpenAppSettings = openAppSettings,
    )
    val alarmList = alarmRows(
        settings = alarmSettings,
        showNotificationHint = alarmNotificationHint(alarmSettings, notificationsEnabled),
        onOpenAppSettings = openAppSettings,
        onVoltageEnabledChange = alarmVm::setVoltageEnabled,
        onCoolantEnabledChange = alarmVm::setCoolantEnabled,
        onFaultsEnabledChange = alarmVm::setFaultsEnabled,
        onVoltageNoticeChange = alarmVm::setVoltageNoticeDeciV,
        onVoltageWarningChange = alarmVm::setVoltageWarningDeciV,
        onCoolantNoticeChange = alarmVm::setCoolantNoticeC,
        onCoolantWarningChange = alarmVm::setCoolantWarningC,
    )
    val recordingList = recordingRows(logOnlyDtc, recordingVm)
    val vehicleList = vehicleRows(
        navController,
        FuelSettingsUi(fuelRangeFullKm, fuelLearned, fuelCapacityDl, fuelReserveKm),
        fuelVm::setRangeFullKm,
        fuelVm::setTankCapacityDl,
        fuelVm::setReserveKm,
        remindersEnabled = maintenanceRemindersEnabled,
        showReminderHint = maintenanceReminderHint(maintenanceRemindersEnabled, notificationsEnabled),
        // Beim Einschalten fragt der Schalter die Benachrichtigungen selbst (ein Nutzer, der nur das Logbuch benutzt, wuerde sonst nie gefragt).
        onRemindersChange = { on ->
            handleReminderSwitch(
                on = on,
                askNotifications = shouldAskNotifications(Build.VERSION.SDK_INT, notificationPermissionGranted(context), NotificationPromptMemory.askedThisProcess),
                setEnabled = reminderVm::setEnabled,
                requestNotifications = {
                    NotificationPromptMemory.askedThisProcess = true
                    requester.request(optionalPermissions()) { }
                },
            )
        },
        onOpenAppSettings = openAppSettings,
    )
    val infoList = infoRows(navController, crashVm)

    // Die Zustandszeile je Kategorie aus den schon gesammelten Zustaenden.
    val resources = LocalResources.current
    val facts = SettingsFacts(
        // Die Demo nennt sich mit dem uebersetzten Namen, nicht mit der englischen Konstante des ViewModels.
        connectedDeviceName = if (state.demoActive) resources.getString(R.string.demo_device_name) else state.connectedDevice?.takeIf { it.isNotBlank() },
        isConnecting = state.isConnecting,
        hasConnectionError = state.error != null,
        theme = theme,
        useImperial = useImperial,
        enabledAlarmCount = listOf(alarmSettings.voltageEnabled, alarmSettings.coolantEnabled, alarmSettings.faultsEnabled).count { it },
        logOnlyDtc = logOnlyDtc,
        rangeFullKm = fuelRangeFullKm,
        versionName = BuildConfig.VERSION_NAME,
    )
    val summaries = SettingsCategory.entries.associateWith { categorySummary(it, facts).text(resources) }

    // One page, six categories (AOSP settings guideline: related settings clustered under a heading and hairlines): two panes on a wide window,
    // the category list and its detail on a narrow one. Sub-pages are LINK rows with a summary and a chevron; every switch is a whole-row toggle.
    SettingsHost(
        rows = mapOf(
            SettingsCategory.Connection to connectionList,
            SettingsCategory.Display to displayList,
            SettingsCategory.Alarms to alarmList,
            SettingsCategory.Recording to recordingList,
            SettingsCategory.Vehicle to vehicleList,
            SettingsCategory.Info to infoList,
        ),
        summaries = summaries,
        connectionError = state.error,
        initialCategory = initialCategory,
        layoutOverride = layoutOverride,
        crashReportingAvailable = crashVm.available,
    )
}
