package de.adv990de.obd2.ui.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import de.adv990de.obd2.ui.components.AppHorizontalDivider
import de.adv990de.obd2.R
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.track.RoadbookSensitivity
import de.adv990de.obd2.ui.DriveStateViewModel
import de.adv990de.obd2.ui.navigation.Screen
import de.adv990de.obd2.ui.navigation.openDataTransfer
import de.adv990de.obd2.ui.navigation.openSubPage
import de.adv990de.obd2.ui.permission.BluetoothPermissionPrompt
import de.adv990de.obd2.ui.permission.BluetoothPermissionState

/*
 * Die Zeilen der Einstellungsseite, je Kategorie eine Funktion (`SettingsCategory`): `connectionRows`, `displayRows`, `recordingRows`, `vehicleRows`
 * und `infoRows` hier, `alarmRows` in `AlarmSettingsSection.kt`. Jede liefert eine Liste von [SettingsRow]; `SettingsScreen` setzt sie unter die Gruppenüberschrift.
 * Die Funktionen sind bewusst keine Composables: sie lesen nichts aus der Komposition (alles Composable steht in den `content`-Lambdas der Zeilen), und so bleibt
 * `LazyListScope.alarmSection` (Vorschau, Geräte-Test) aus dem nicht-composable Aufbau der `LazyColumn` heraus aufrufbar.
 */

internal fun connectionRows(
    state: SettingsUiState,
    vm: SettingsViewModel,
    showAllBtDevices: Boolean,
    watchdogTimeoutSeconds: Int,
    reconnectBaseDelaySeconds: Int,
    bluetoothPermission: BluetoothPermissionState,
    onGrantBluetooth: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onConnect: (ScannedDevice) -> Unit,
    onOpenPairingHelp: () -> Unit,
): List<SettingsRow> = buildList {
    // Die Demo steht ueber der Liste der gekoppelten Geraete und gehoert nicht in den Scanner: sie braucht keine Bluetooth-Berechtigung. Der Fehler "Berechtigung fehlt" erscheint daneben.
    add(SettingsRow("connection.demo") {
        DemoEntryRow(
            demoActive = state.demoActive,
            block = state.demoBlock,
            onStart = { vm.startDemo() },
            onEnd = { vm.disconnect() },
        )
        AppHorizontalDivider()
    })
    // Ohne Bluetooth-Berechtigung (nie erteilt oder frueher abgelehnt) steht hier der Weg dorthin statt einer leeren Geraeteliste: Hinweis, "Berechtigung erteilen" und, nach einer Ablehnung,
    // der Weg in die App-Einstellungen. Eine bedingte Zeile, die es nur ohne Berechtigung gibt.
    if (!bluetoothPermission.granted) {
        add(SettingsRow("connection.bluetooth_permission_hint") {
            BluetoothPermissionPrompt(state = bluetoothPermission, onGrant = onGrantBluetooth, onOpenSettings = onOpenAppSettings)
            AppHorizontalDivider()
        })
    }
    add(SettingsRow("connection.paired_devices_title") {
        Text(
            stringResource(R.string.settings_paired_devices),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (state.isConnecting) LinearProgressIndicator(Modifier.fillMaxWidth())
    })
    add(SettingsRow("connection.show_all_devices") {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_show_all_bt_devices),
            summary = stringResource(R.string.settings_show_all_bt_devices_desc),
            checked = showAllBtDevices,
            onCheckedChange = { vm.toggleShowAllBtDevices() },
        )
        AppHorizontalDivider()
    })
    for (device in state.bondedDevices) {
        add(SettingsRow("connection.device.${device.address}") {
            val isConnected = device.address == state.connectedDeviceAddress
            DeviceRow(
                device = device,
                onClick = { onConnect(device) },
                onDisconnect = { vm.disconnect() },
                enabled = !state.isConnecting,
                isLastConnected = device.address == state.lastDeviceAddress,
                isConnected = isConnected
            )
            AppHorizontalDivider()
        })
    }
    // "Keine gekoppelten Geraete" nur mit Berechtigung: ohne sie ist die Liste leer, weil sie nicht gelesen werden darf, nicht weil nichts gekoppelt ist (der Hinweis oben sagt es).
    if (state.bondedDevices.isEmpty() && bluetoothPermission.granted) {
        add(SettingsRow("connection.no_devices") {
            Text(
                stringResource(R.string.settings_no_paired_devices),
                modifier = Modifier.padding(vertical = 8.dp)
            )
            // Wer noch nichts gekoppelt hat, braucht den Weg dorthin: die Koppelhilfe (56 dp, handschuhtauglich).
            TextButton(onClick = onOpenPairingHelp, modifier = Modifier.heightIn(min = 56.dp).testTag(PAIRING_HELP_NO_DEVICES_LINK_TEST_TAG)) {
                Text(stringResource(R.string.pairing_open_from_list))
            }
        })
    }
    add(SettingsRow("connection.pairing_help") {
        SettingsLinkRow(
            title = stringResource(R.string.pairing_title),
            summary = stringResource(R.string.pairing_row_summary),
            onClick = onOpenPairingHelp,
        )
        // Keine eigene Trennlinie: die Zeile "connection.devices_divider" folgt direkt (sonst doppelte Haarlinie).
    })
    add(SettingsRow("connection.devices_divider") { AppHorizontalDivider() })
    add(SettingsRow("connection.watchdog_timeout") {
        ChoiceSetting(
            headline = stringResource(R.string.settings_obd_watchdog_timeout),
            supportingText = stringResource(R.string.settings_obd_watchdog_timeout_desc),
            options = AppPreferences.OBD_WATCHDOG_TIMEOUT_OPTIONS_SECONDS,
            selected = watchdogTimeoutSeconds,
            onSelect = vm::setObdWatchdogTimeoutSeconds,
            optionDescriptionPlural = R.plurals.settings_seconds_a11y,
            modifier = Modifier.testTag(OBD_WATCHDOG_CHOICE_TEST_TAG),
        )
        AppHorizontalDivider()
    })
    add(SettingsRow("connection.reconnect_base_delay") {
        // Shows what the chosen base really means (the waits are doubled per attempt) —
        // derived from the production reconnectDelays(), so it cannot drift.
        val backoff = remember(reconnectBaseDelaySeconds) {
            reconnectBackoffSummary(reconnectBaseDelaySeconds)
        }
        ChoiceSetting(
            headline = stringResource(R.string.settings_reconnect_base_delay),
            supportingText = stringResource(R.string.settings_reconnect_base_delay_desc),
            options = AppPreferences.RECONNECT_BASE_DELAY_OPTIONS_SECONDS,
            selected = reconnectBaseDelaySeconds,
            onSelect = vm::setReconnectBaseDelaySeconds,
            optionDescriptionPlural = R.plurals.settings_seconds_a11y,
            additionalSupportingText = stringResource(
                R.string.settings_reconnect_base_delay_series,
                backoff.delaysSeconds.joinToString(" · "),
                formatMinutesSeconds(backoff.totalSeconds)
            ),
            modifier = Modifier.testTag(RECONNECT_BASE_DELAY_CHOICE_TEST_TAG),
        )
        AppHorizontalDivider()
    })
}

/** Alles, was die Gruppe „Dashboard & Anzeige“ von `SettingsScreen` braucht: Werte der ViewModels und die zwei Entscheidungen, die die Berechtigung betreffen. */
internal class DisplaySettingsState(
    val theme: String,
    val useImperial: Boolean,
    val dimInDark: Boolean,
    val trackMapsEnabled: Boolean,
    val roadbookEnabled: Boolean,
    val roadbookSensitivity: Int,
    val hideNavOnDrive: Boolean,
    val showWeatherPermissionHint: Boolean,
    val useGpsSpeed: Boolean,
    val showGpsPermissionHint: Boolean,
    val rpmBlinkThreshold: Int,
    val rpmDynamicThreshold: Boolean,
)

internal fun displayRows(
    state: DisplaySettingsState,
    displayVm: DisplaySettingsViewModel,
    driveVm: DriveStateViewModel,
    navController: NavController,
    onGpsSpeedChange: (Boolean) -> Unit,
    onOpenAppSettings: () -> Unit,
): List<SettingsRow> = buildList {
    add(SettingsRow("display.theme") {
        ThemePickerItem(theme = state.theme, onThemeChange = { displayVm.setTheme(it) })
        AppHorizontalDivider()
    })
    add(SettingsRow("display.imperial_units") {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_imperial_units),
            summary = stringResource(R.string.settings_imperial_units_desc),
            checked = state.useImperial,
            onCheckedChange = { displayVm.toggleUseImperial() },
        )
        AppHorizontalDivider()
    })
    add(SettingsRow("display.dim_in_dark") {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_dim_in_dark),
            summary = stringResource(R.string.settings_dim_in_dark_desc),
            checked = state.dimInDark,
            onCheckedChange = { displayVm.setDimInDark(it) },
            modifier = Modifier.testTag(DIM_IN_DARK_SWITCH_TEST_TAG),
        )
        AppHorizontalDivider()
    })
    add(SettingsRow("display.track_maps") {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_track_maps),
            summary = stringResource(R.string.settings_track_maps_desc),
            checked = state.trackMapsEnabled,
            onCheckedChange = { displayVm.setTrackMapsEnabled(it) },
            modifier = Modifier.testTag(TRACK_MAPS_SWITCH_TEST_TAG),
        )
        AppHorizontalDivider()
    })
    add(SettingsRow("display.roadbook") {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_roadbook),
            summary = stringResource(R.string.settings_roadbook_desc),
            checked = state.roadbookEnabled,
            onCheckedChange = { displayVm.setRoadbookEnabled(it) },
            modifier = Modifier.testTag(ROADBOOK_SWITCH_TEST_TAG),
        )
        AppHorizontalDivider()
    })
    if (state.roadbookEnabled) {
        add(SettingsRow("display.roadbook_sensitivity") {
            val labels = mapOf(
                RoadbookSensitivity.ONLY_SHARP.level to stringResource(R.string.roadbook_sens_only_sharp),
                RoadbookSensitivity.STANDARD.level to stringResource(R.string.roadbook_sens_default),
                RoadbookSensitivity.ALSO_SLIGHT.level to stringResource(R.string.roadbook_sens_also_slight),
            )
            val descriptions = mapOf(
                RoadbookSensitivity.ONLY_SHARP.level to stringResource(R.string.roadbook_sens_only_sharp_desc),
                RoadbookSensitivity.STANDARD.level to stringResource(R.string.roadbook_sens_default_desc),
                RoadbookSensitivity.ALSO_SLIGHT.level to stringResource(R.string.roadbook_sens_also_slight_desc),
            )
            ChoiceSetting(
                headline = stringResource(R.string.settings_roadbook_sensitivity),
                supportingText = stringResource(R.string.settings_roadbook_sensitivity_desc),
                options = RoadbookSensitivity.OPTIONS,
                selected = state.roadbookSensitivity,
                onSelect = displayVm::setRoadbookSensitivity,
                modifier = Modifier.testTag(ROADBOOK_SENSITIVITY_CHOICE_TEST_TAG),
                optionLabel = { labels.getValue(it) },
                optionDescription = { descriptions.getValue(it) },
            )
            AppHorizontalDivider()
        })
    }
    add(SettingsRow("display.hide_nav_on_drive") {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_hide_nav_on_drive),
            summary = stringResource(R.string.settings_hide_nav_on_drive_desc),
            checked = state.hideNavOnDrive,
            // Die Standortanfrage selbst laeuft ausschliesslich ueber
            // LaunchedEffect(hideNavOnDrive) in SettingsScreen (reagiert auf genau diese
            // Zustandsaenderung) — das mirrort, wie useGpsSpeed seine
            // Hintergrund-Standort-Eskalation ausschliesslich ueber deren eigenen
            // LaunchedEffect abwickelt statt zusaetzlich hier direkt.
            onCheckedChange = { driveVm.toggleHideNavOnDrive() },
            modifier = Modifier.testTag(HIDE_NAV_ON_DRIVE_SWITCH_TEST_TAG),
        )
        AppHorizontalDivider()
    })
    // Die Berechtigung wird nur EINMAL angefragt; wer "Nicht erlauben" waehlte, sah nie, warum die
    // Aussentemperatur fehlt (B21).
    if (state.showWeatherPermissionHint) {
        add(SettingsRow("display.weather_permission_hint") {
            PermissionHintRow(
                text = stringResource(R.string.settings_weather_permission_missing),
                buttonLabel = stringResource(R.string.settings_permission_open_settings),
                onOpenSettings = onOpenAppSettings,
                modifier = Modifier.testTag(WEATHER_PERMISSION_HINT_TEST_TAG),
            )
            AppHorizontalDivider()
        })
    }
    add(SettingsRow("display.gps_speed") {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_gps_speed),
            summary = stringResource(R.string.settings_gps_speed_desc),
            checked = state.useGpsSpeed,
            onCheckedChange = onGpsSpeedChange,
            modifier = Modifier.testTag(GPS_SPEED_SWITCH_TEST_TAG),
        )
        AppHorizontalDivider()
    })
    // Schalter AN, Berechtigung weg (entzogen / "Nur dieses Mal" abgelaufen) oder die Anfrage ohne genauen
    // Standort beantwortet: GPS liefert still nichts — der Hinweis sagt es (B10, B21).
    if (state.showGpsPermissionHint) {
        add(SettingsRow("display.gps_permission_hint") {
            PermissionHintRow(
                text = stringResource(R.string.settings_gps_permission_missing),
                buttonLabel = stringResource(R.string.settings_permission_open_settings),
                onOpenSettings = onOpenAppSettings,
                modifier = Modifier.testTag(GPS_PERMISSION_HINT_TEST_TAG),
            )
            AppHorizontalDivider()
        })
    }
    // Fruehere eigene Seite "Dashboard konfigurieren": Blinkgrenze + dynamische Schwelle.
    add(SettingsRow("display.rpm_threshold") {
        RpmThresholdSection(
            rpmBlinkThreshold = state.rpmBlinkThreshold,
            rpmDynamicThreshold = state.rpmDynamicThreshold,
            onThresholdChangeFinished = displayVm::setRpmBlinkThreshold,
            onDynamicThresholdChange = displayVm::setRpmDynamicThreshold,
        )
    })
    add(SettingsRow("display.gear_ratios") {
        SettingsLinkRow(
            title = stringResource(R.string.settings_gear_ratios),
            summary = stringResource(R.string.settings_gear_ratios_summary),
            onClick = { navController.openSubPage(Screen.GearSettings.route) },
        )
        AppHorizontalDivider()
    })
}

internal fun recordingRows(
    logOnlyDtc: Boolean,
    recordingVm: RecordingSettingsViewModel,
): List<SettingsRow> = listOf(
    SettingsRow("recording.log_only_dtc") {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_log_only_dtc),
            summary = stringResource(R.string.settings_log_only_dtc_desc),
            checked = logOnlyDtc,
            onCheckedChange = { recordingVm.toggleLogOnlyDtc() },
        )
        AppHorizontalDivider()
    },
)

internal fun vehicleRows(
    navController: NavController,
    fuel: FuelSettingsUi,
    onFuelRangeChange: (Int) -> Unit,
    onFuelCapacityChange: (Int) -> Unit,
    onFuelReserveChange: (Int) -> Unit,
    remindersEnabled: Boolean,
    showReminderHint: Boolean,
    onRemindersChange: (Boolean) -> Unit,
    onOpenAppSettings: () -> Unit,
): List<SettingsRow> = buildList {
    // Reichweite bei vollem Tank: Grundlage der virtuellen Tankanzeige (ohne Wert bleibt die Anzeige ausgeblendet); mit Tankinhalt aus dem Logbuch berechnet.
    add(SettingsRow("vehicle.fuel_range") {
        FuelRangeSettingRow(rangeFullKm = fuel.rangeFullKm, onRangeChange = onFuelRangeChange, learned = fuel.learned)
        AppHorizontalDivider()
    })
    // Tankinhalt: macht aus dem Verbrauch des Logbuchs die Reichweite (nur der Nutzer kennt ihn, die App fragt kein Fahrzeug).
    add(SettingsRow("vehicle.fuel_capacity") {
        FuelCapacitySettingRow(capacityDl = fuel.tankCapacityDl, onCapacityChange = onFuelCapacityChange)
        AppHorizontalDivider()
    })
    // Reserve der Tankanzeige: eine Marke im Balken, unter der die Zahl rot wird (kein Alarm).
    add(SettingsRow("vehicle.fuel_reserve") {
        FuelReserveSettingRow(reserveKm = fuel.reserveKm, onReserveChange = onFuelReserveChange)
        AppHorizontalDivider()
    })
    // Wartungsintervalle des Logbuchs (Phase 3): ohne Vorgabe, der Nutzer nennt die Werte.
    add(SettingsRow("vehicle.maintenance_intervals") {
        SettingsLinkRow(
            title = stringResource(R.string.settings_maintenance_title),
            summary = stringResource(R.string.settings_maintenance_summary),
            onClick = { navController.openSubPage(Screen.MaintenanceIntervals.route) },
            modifier = Modifier.testTag(MAINTENANCE_LINK_TEST_TAG),
        )
        AppHorizontalDivider()
    })

    // Erinnerung an fällige Wartung (Phase B): eine Systembenachrichtigung, standardmäßig aus; der Nutzer schaltet sie ein. Das Dashboard bekommt kein Band.
    add(SettingsRow("vehicle.maintenance_reminders") {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_maintenance_reminders_title),
            summary = stringResource(R.string.settings_maintenance_reminders_summary),
            checked = remindersEnabled,
            onCheckedChange = onRemindersChange,
            modifier = Modifier.testTag(MAINTENANCE_REMINDER_SWITCH_TEST_TAG),
        )
        AppHorizontalDivider()
    })
    // Ohne Benachrichtigungen kann die Erinnerung nichts zeigen — der Nutzer erfährt es hier, nicht erst, wenn eine Wartung überfällig ist.
    if (showReminderHint) {
        add(SettingsRow("vehicle.maintenance_reminders_hint") {
            PermissionHintRow(
                text = stringResource(R.string.settings_maintenance_reminders_hint),
                buttonLabel = stringResource(R.string.settings_permission_open_settings),
                onOpenSettings = onOpenAppSettings,
                modifier = Modifier.testTag(MAINTENANCE_REMINDER_HINT_TEST_TAG),
            )
            AppHorizontalDivider()
        })
    }
}

internal fun infoRows(navController: NavController, crashVm: CrashReportingSettingsViewModel): List<SettingsRow> = buildList {
    // Nur in einer Version mit eingebautem DSN: ohne ihn gibt es nichts, was dieser Schalter abschalten koennte (QS B33).
    if (crashVm.available) {
        add(SettingsRow("info.crash_reports") {
            val crashReportsEnabled by crashVm.enabled.collectAsStateWithLifecycle()
            SettingsSwitchRow(
                title = stringResource(R.string.settings_crash_reports_title),
                summary = stringResource(R.string.settings_crash_reports_summary),
                checked = crashReportsEnabled,
                onCheckedChange = { crashVm.setEnabled(it) },
                modifier = Modifier.testTag(CRASH_REPORTS_SWITCH_TEST_TAG),
            )
            AppHorizontalDivider()
        })
    }
    add(SettingsRow("info.data_transfer") {
        SettingsLinkRow(
            title = stringResource(R.string.settings_data_transfer),
            summary = stringResource(R.string.settings_data_transfer_summary),
            onClick = { navController.openDataTransfer(Screen.DataTransfer.routeFor()) },
        )
        AppHorizontalDivider()
    })
    add(SettingsRow("info.app_logs") {
        SettingsLinkRow(
            title = stringResource(R.string.settings_app_logs),
            summary = stringResource(R.string.settings_app_logs_summary),
            onClick = { navController.openSubPage(Screen.AppLogs.route) },
        )
        AppHorizontalDivider()
    })
    add(SettingsRow("info.crash_logs") {
        SettingsLinkRow(
            title = stringResource(R.string.settings_crash_logs),
            summary = stringResource(R.string.settings_crash_logs_summary),
            onClick = { navController.openSubPage(Screen.CrashReports.route) },
        )
        AppHorizontalDivider()
    })
    add(SettingsRow("info.app_info") {
        SettingsLinkRow(
            title = stringResource(R.string.settings_app_info),
            summary = stringResource(R.string.settings_app_info_summary),
            onClick = { navController.openSubPage(Screen.AppInfo.route) },
        )
        AppHorizontalDivider()
    })
    // Oeffnet den Willkommensbildschirm noch einmal; das Ansehen aendert den Erledigt-Merker nicht (erst ein Weg dort setzt ihn, und der steht dann ohnehin).
    add(SettingsRow("info.onboarding") {
        SettingsLinkRow(
            title = stringResource(R.string.settings_onboarding_title),
            summary = stringResource(R.string.settings_onboarding_summary),
            onClick = { navController.openSubPage(Screen.Welcome.route) },
        )
        AppHorizontalDivider()
    })
}
