// app/src/main/java/de/adv990de/obd2/data/AppPreferences.kt
package de.adv990de.obd2.data

import android.bluetooth.BluetoothAdapter
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import de.adv990de.obd2.alarm.AlarmSettings
import de.adv990de.obd2.logbook.DueState
import de.adv990de.obd2.logbook.GpsOdometer
import de.adv990de.obd2.logbook.LogType
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.obd.PidRegistry
import de.adv990de.obd2.track.RoadbookSensitivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Eine beschaedigte Einstellungsdatei wird durch leere Einstellungen ersetzt (= alle Standardwerte).
 * Ohne diesen Handler wirft der erste Lesezugriff — schon beim Theme in `MainActivity` — und die App
 * stuerzte bei jedem Start erneut ab, bis der Nutzer die App-Daten loescht. Verlust der Einstellungen
 * ist der kleinere Schaden. Als Funktion herausgezogen, damit der Test denselben Handler benutzt.
 */
internal fun appPreferencesCorruptionHandler(): ReplaceFileCorruptionHandler<Preferences> =
    ReplaceFileCorruptionHandler { emptyPreferences() }

// Top-level extension — single DataStore instance per Application context
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_prefs",
    corruptionHandler = appPreferencesCorruptionHandler(),
)

@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val bluetoothAdapter: BluetoothAdapter
) {
    companion object {
        private val KEY_DEVICE_ADDRESS = stringPreferencesKey("device_address")
        private val KEY_DEVICE_NAME    = stringPreferencesKey("device_name")
        private val KEY_DEVICE_TYPE    = stringPreferencesKey("device_type")
        private val KEY_SHOW_ALL_BT_DEVICES = booleanPreferencesKey("show_all_bt_devices")
        private val KEY_SLOT_PIDS      = stringPreferencesKey("slot_pids")
        private val KEY_LOG_ONLY_DTC   = booleanPreferencesKey("log_only_dtc_sessions")
        // Nicht mehr gelesen (seit 1.28.0: die Aufzeichnung schreibt, was abgefragt wird, ohne weiteren Filter), aber bei Nutzern noch im
        // DataStore: `log_only_discovered_pids`, `unlogged_pid_ids`, `logged_pid_ids`. Diese Namen nicht mit anderer Bedeutung wiederverwenden.
        private val KEY_HIDE_NAV_ON_DRIVE = booleanPreferencesKey("hide_nav_on_drive")
        private val KEY_DIM_IN_DARK = booleanPreferencesKey("dim_in_dark")
        private val KEY_ROADBOOK_ENABLED = booleanPreferencesKey("roadbook_enabled")
        private val KEY_TRACK_MAPS_ENABLED = booleanPreferencesKey("track_maps_enabled")
        private val KEY_ROADBOOK_SENSITIVITY = intPreferencesKey("roadbook_sensitivity")
        private val KEY_CRASH_REPORTS_ENABLED = booleanPreferencesKey("crash_reports_enabled")
        private val KEY_CRASH_LOG_LAST_SEEN_MS = longPreferencesKey("crash_log_last_seen_ms")
        private val KEY_USE_GPS_SPEED = booleanPreferencesKey("use_gps_speed")
        // Nicht mehr gelesen (seit 2026-11-10: kein Hintergrund-Standort mehr), aber bei Nutzern noch im DataStore: `background_location_prompted`.
        // Diesen Namen nicht mit anderer Bedeutung wiederverwenden.
        private val KEY_WEATHER_LOCATION_PROMPTED = booleanPreferencesKey("weather_location_prompted")
        // Der Willkommensbildschirm ist erledigt (jeder Weg und "Ueberspringen" setzen ihn). Persistierter Zustand: dieser Name wird nie umbenannt.
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_USE_IMPERIAL      = booleanPreferencesKey("use_imperial")
        private val KEY_THEME             = stringPreferencesKey("theme")
        private val KEY_RPM_BLINK_THRESHOLD = intPreferencesKey("rpm_blink_threshold")
        private val KEY_RPM_DYNAMIC_THRESHOLD = booleanPreferencesKey("rpm_dynamic_threshold")
        private val KEY_OBD_WATCHDOG_TIMEOUT_SECONDS = intPreferencesKey("obd_watchdog_timeout_seconds")
        private val KEY_RECONNECT_BASE_DELAY_SECONDS = intPreferencesKey("reconnect_base_delay_seconds")
        val DEFAULT_SLOT_PIDS: List<String> = List(4) { i -> PidRegistry.defaults.getOrNull(i)?.id ?: "" }
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT  = "light"
        const val THEME_DARK   = "dark"
        const val THEME_BLUE  = "blue"
        const val THEME_AMBER = "amber"
        const val THEME_GREEN = "green"
        // Aus Reifengroesse 150/70-18 berechnet (siehe Design-Spec): (18*25.4 + 2*150*0.70) * PI
        const val DEFAULT_WHEEL_CIRCUMFERENCE_MM = 2096f
        const val DEFAULT_PRIMARY_RATIO = 1.9143f    // 67/35
        const val DEFAULT_SECONDARY_RATIO = 2.625f   // 42/16
        val DEFAULT_GEAR_RATIOS: List<Float> =
            listOf(2.9167f, 2.1333f, 1.6667f, 1.35f, 1.125f, 1.04f)
        // Deutlich ueber normalem Timeout-Rauschen (ein einzelner PID-Timeout ist bereits 5s),
        // aber kurz genug, dass der Fahrer nicht lange auf eingefrorene Werte schaut.
        const val DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS = 20
        // Feste Auswahl in den Einstellungen (ChoiceSetting) statt freier Zahleneingabe. Die
        // kleinste Option liegt deutlich ueber normalem Timeout-Rauschen: bei wenigen Sekunden
        // wuerde der Watchdog schon dabei staendig einen Reconnect erzwingen. Der Default muss
        // in der Liste stehen — sonst wuerde eine unberuehrte Installation ihren eigenen Default
        // auf einen anderen Wert umdeuten (ChoiceOptionsTest). Aufsteigend sortiert: die Segmente
        // werden in Listenreihenfolge angezeigt.
        val OBD_WATCHDOG_TIMEOUT_OPTIONS_SECONDS: List<Int> = listOf(10, 20, 30, 60, 120)
        // Backlog-Cleanup (Sweep 2026-09-28/29): vorher hartcodiert in ConnectionCoordinator.kt
        // als RECONNECT_DELAYS = listOf(3_000L, 6_000L, ...). 3s als Basis reproduziert exakt
        // diese bisherigen Werte (3, 6, 12, 24, 48s, s. ConnectionCoordinator.reconnectDelays()).
        const val DEFAULT_RECONNECT_BASE_DELAY_SECONDS = 3
        // Feste Auswahl wie bei den Watchdog-Optionen oben. Die kleinste Option ist > 0: bei 0s
        // wuerde der erste Versuch ohne jede Wartezeit sofort feuern, noch bevor der Adapter
        // eine reale Chance hatte, sich vom vorherigen Abbruch zu erholen.
        val RECONNECT_BASE_DELAY_OPTIONS_SECONDS: List<Int> = listOf(3, 10, 30)
    }

    /**
     * Alle Lesezugriffe laufen hierueber: Ein E/A-Fehler beim Lesen (voller oder defekter Speicher)
     * liefert leere Einstellungen = Standardwerte statt einer Ausnahme im Flow, die bis in die UI
     * durchschluege. Alles andere (Programmierfehler) wird weitergereicht. Vor den Flows deklariert,
     * weil Kotlin Property-Initialisierer in Reihenfolge ausfuehrt.
     */
    private val data: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    suspend fun persistDevice(device: ScannedDevice) {
        if (device.device == null) return   // simulator and demo – nothing to persist
        dataStore.edit { prefs ->
            prefs[KEY_DEVICE_ADDRESS] = device.address
            prefs[KEY_DEVICE_NAME]    = device.name
            prefs[KEY_DEVICE_TYPE]    = device.type.name
        }
    }

    val lastDevice: Flow<ScannedDevice?> = data.map { prefs ->
        val address = prefs[KEY_DEVICE_ADDRESS] ?: return@map null
        val name    = prefs[KEY_DEVICE_NAME]    ?: return@map null
        val type    = prefs[KEY_DEVICE_TYPE]
            ?.let { try { BtType.valueOf(it) } catch (_: IllegalArgumentException) { null } }
            ?: return@map null
        if (type == BtType.SIMULATOR || type == BtType.DEMO) return@map null   // never persisted; guard against stale data
        val btDevice = try {
            bluetoothAdapter.getRemoteDevice(address)
        } catch (_: Exception) { return@map null }
        ScannedDevice(btDevice, type, name)
    }

    // ── Device / BT preferences ───────────────────────────────────────────────

    val showAllBtDevices: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_SHOW_ALL_BT_DEVICES] ?: false
    }

    suspend fun setShowAllBtDevices(enabled: Boolean) {
        dataStore.edit { it[KEY_SHOW_ALL_BT_DEVICES] = enabled }
    }

    // ── Recording preferences ─────────────────────────────────────────────────

    val logOnlyDtcSessions: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_LOG_ONLY_DTC] ?: false
    }

    suspend fun setLogOnlyDtcSessions(enabled: Boolean) {
        dataStore.edit { it[KEY_LOG_ONLY_DTC] = enabled }
    }

    // ── Drive state preferences ───────────────────────────────────────────────

    val hideNavOnDrive: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_HIDE_NAV_ON_DRIVE] ?: false
    }

    suspend fun setHideNavOnDrive(enabled: Boolean) {
        dataStore.edit { it[KEY_HIDE_NAV_ON_DRIVE] = enabled }
    }

    /**
     * Ob die App bei Daemmerung und Dunkelheit die Helligkeit absenkt (Lichtsensor, s. `ui/theme/AmbientBrightness.kt`). Standard **an** (Nutzerwunsch 2026-11-18);
     * aus heisst volle Helligkeit, wie bis 1.46.0.
     */
    val dimInDark: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_DIM_IN_DARK] ?: true
    }

    suspend fun setDimInDark(enabled: Boolean) {
        dataStore.edit { it[KEY_DIM_IN_DARK] = enabled }
    }

    /**
     * Ob die App die Karte eines Tracks selbst aus Protomaps laedt (nur im WLAN; Standard **aus** seit 2026-11-30 auf Entscheidung des Nutzers: Einschalten ist die Einwilligung, dass die Nummern der Kartenkacheln an Protomaps gehen —
     * bis 1.52.0 war der Standard an). Aus heisst: es geht nichts an Protomaps, ausser der Nutzer loest es fuer einen Track selbst aus („Karte laden“, „Aktualisieren“); vorhandene Karten bleiben.
     * Wer den Schalter schon einmal bedient hat, behaelt seinen Wert (der Schluessel steht dann im Speicher); alle anderen haben jetzt „aus“. Der Schluessel ist persistierter Zustand — nie umbenennen.
     */
    val trackMapsEnabled: Flow<Boolean> = data.map { prefs -> prefs[KEY_TRACK_MAPS_ENABLED] ?: false }

    suspend fun setTrackMapsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_TRACK_MAPS_ENABLED] = enabled }
    }

    /** Ob das Roadbook-HUD beim Nachfahren erscheint (Standard **an**). Der Schluessel ist persistierter Zustand — nie umbenennen. */
    val roadbookEnabled: Flow<Boolean> = data.map { prefs -> prefs[KEY_ROADBOOK_ENABLED] ?: true }

    suspend fun setRoadbookEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_ROADBOOK_ENABLED] = enabled }
    }

    /**
     * Wie viele Richtungsaenderungen das HUD zeigt: 1 = nur scharfe, **2 = Standard**, 3 = auch leichte ([de.adv990de.obd2.track.RoadbookSensitivity]). Ein unbekannter gespeicherter Wert
     * liest als Standard. Der Schluessel ist persistierter Zustand — nie umbenennen.
     */
    val roadbookSensitivity: Flow<Int> = data.map { prefs ->
        val stored = prefs[KEY_ROADBOOK_SENSITIVITY]
        if (stored != null && stored in RoadbookSensitivity.OPTIONS) stored else RoadbookSensitivity.DEFAULT_LEVEL
    }

    suspend fun setRoadbookSensitivity(level: Int) {
        require(level in RoadbookSensitivity.OPTIONS) { "Unbekannte Empfindlichkeit: $level" }
        dataStore.edit { it[KEY_ROADBOOK_SENSITIVITY] = level }
    }

    /**
     * Ob Absturzberichte an Sentry gehen duerfen (nur wirksam, wenn die Version mit DSN gebaut ist, s.
     * `CrashReportingController`). Standard an: Eine Version mit DSN meldete schon vor diesem Schalter — er aendert
     * das Verhalten nur fuer den, der ihn ausschaltet.
     */
    val crashReportsEnabled: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_CRASH_REPORTS_ENABLED] ?: true
    }

    suspend fun setCrashReportsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_CRASH_REPORTS_ENABLED] = enabled }
    }

    /**
     * Der Zeitpunkt (Millisekunden) des neuesten Absturzberichts, den der Nutzer schon angesehen hat: ein Bericht, dessen Absturz spaeter war, gilt als neu
     * (Hinweis beim Start, Marke "neu"). Persistierter Zustand — nie umbenennen; geht nicht ins Sicherungspaket (`SettingsCatalog.excluded`).
     */
    val crashLogLastSeenMs: Flow<Long> = data.map { prefs -> prefs[KEY_CRASH_LOG_LAST_SEEN_MS] ?: 0L }

    suspend fun setCrashLogLastSeenMs(ms: Long) {
        dataStore.edit { it[KEY_CRASH_LOG_LAST_SEEN_MS] = ms }
    }

    /** Geschwindigkeit aus dem GPS, wenn das Fahrzeug PID 010D nicht liefert. Standard aus:
     *  die Standortberechtigung wird erst angefragt, wenn der Nutzer das Feature einschaltet. */
    val useGpsSpeed: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_USE_GPS_SPEED] ?: false
    }.distinctUntilChanged() // DataStore emits on every write; ReadingsPipeline restarts the GPS listener on each emission (DAT-13)

    suspend fun setUseGpsSpeed(enabled: Boolean) {
        dataStore.edit { it[KEY_USE_GPS_SPEED] = enabled }
    }

    /** Ob die Standortanfrage fuer die Aussentemperatur (hideNavOnDrive-Schalter) schon einmal
     *  gezeigt wurde. Verhindert, dass der System-Dialog bei jedem Settings-Besuch/jeder
     *  Rotation erneut aufpoppt, solange weder FINE noch COARSE erteilt ist. */
    val weatherLocationPrompted: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_WEATHER_LOCATION_PROMPTED] ?: false
    }

    suspend fun setWeatherLocationPrompted(value: Boolean) {
        dataStore.edit { it[KEY_WEATHER_LOCATION_PROMPTED] = value }
    }

    /**
     * Ob der Willkommensbildschirm erledigt ist (Standard falsch). Jeder seiner Wege und "Ueberspringen" setzen ihn; die Zeile "Einfuehrung" in den Einstellungen oeffnet den
     * Bildschirm erneut, ohne ihn zu aendern. Ob er beim Start erscheint, entscheidet zusaetzlich `shouldShowWelcome` (nur nach einer Neuinstallation).
     */
    val onboardingDone: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_ONBOARDING_DONE] ?: false
    }

    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_DONE] = done }
    }

    // ── Display preferences ───────────────────────────────────────────────────

    val useImperial: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_USE_IMPERIAL] ?: false
    }

    suspend fun setUseImperial(enabled: Boolean) {
        dataStore.edit { it[KEY_USE_IMPERIAL] = enabled }
    }

    val theme: Flow<String> = data.map { prefs ->
        prefs[KEY_THEME] ?: THEME_SYSTEM
    }

    suspend fun setTheme(value: String) {
        dataStore.edit { it[KEY_THEME] = value }
    }

    // ── Dashboard preferences ─────────────────────────────────────────────────

    val rpmBlinkThreshold: Flow<Int> = data.map { prefs ->
        prefs[KEY_RPM_BLINK_THRESHOLD] ?: 0
    }

    suspend fun setRpmBlinkThreshold(value: Int) {
        dataStore.edit { it[KEY_RPM_BLINK_THRESHOLD] = value }
    }

    val rpmDynamicThreshold: Flow<Boolean> = data.map { prefs ->
        prefs[KEY_RPM_DYNAMIC_THRESHOLD] ?: false
    }

    suspend fun setRpmDynamicThreshold(enabled: Boolean) {
        dataStore.edit { it[KEY_RPM_DYNAMIC_THRESHOLD] = enabled }
    }

    val slotPids: Flow<List<String>> = data.map { prefs ->
        val raw = prefs[KEY_SLOT_PIDS]
        val parts = if (raw.isNullOrBlank()) DEFAULT_SLOT_PIDS
                    else raw.split(",").map { it.trim() }
        // Always return exactly 4 entries, padding with empty string if parts is shorter.
        List(4) { i -> parts.getOrElse(i) { DEFAULT_SLOT_PIDS.getOrElse(i) { "" } } }
    }.distinctUntilChanged() // DataStore emits on every write; suppress list-equal emissions

    suspend fun setSlotPid(slot: Int, pidId: String) {
        require(slot in 0..3) { "slot must be 0..3" }
        dataStore.edit { prefs ->
            val current = prefs[KEY_SLOT_PIDS]?.split(",")?.map { it.trim() }
                ?: DEFAULT_SLOT_PIDS
            val updated = List(4) { i ->
                if (i == slot) pidId
                else current.getOrElse(i) { DEFAULT_SLOT_PIDS.getOrElse(i) { "" } }
            }
            prefs[KEY_SLOT_PIDS] = updated.joinToString(",")
        }
    }

    // ── Getriebe-Einstellungen (virtuelle Ganganzeige) ────────────────────────
    // Schluessel, Lesen und Schreiben stehen in [GearPreferences] (herausgeloest wie die Alarme und die Wartung); hier nur der unveraenderte oeffentliche Weg.

    private val gear = GearPreferences(dataStore, data)

    val wheelCircumferenceMm: Flow<Float> = gear.wheelCircumferenceMm

    suspend fun setWheelCircumferenceMm(value: Float) = gear.setWheelCircumferenceMm(value)

    val primaryRatio: Flow<Float> = gear.primaryRatio

    suspend fun setPrimaryRatio(value: Float) = gear.setPrimaryRatio(value)

    val secondaryRatio: Flow<Float> = gear.secondaryRatio

    suspend fun setSecondaryRatio(value: Float) = gear.setSecondaryRatio(value)

    /** Gesamt-Getriebeuebersetzung je Gang (Index 0 = 1. Gang ... Index 5 = 6. Gang), ein Schluessel je Gang (s. [GearPreferences.gearRatios]). */
    val gearRatios: Flow<List<Float>> = gear.gearRatios

    suspend fun setGearRatio(index: Int, value: Float) = gear.setGearRatio(index, value)

    // ── Tankanzeige (virtuell, Streckenzaehler — s. de.adv990de.obd2.fuel) ─────────
    // Schluessel, Grenzen, Lesen und Schreiben stehen in [FuelPreferences]; hier nur der unveraenderte oeffentliche Weg.

    private val fuel = FuelPreferences(dataStore, data, dataStore.data)

    /** Reichweite bei vollem Tank in ganzen km; **0 = nicht festgelegt** (die Tankanzeige bleibt ausgeblendet). */
    val fuelRangeFullKm: Flow<Int> = fuel.rangeFullKm

    /** [km] = 0 loescht die Reichweite; sonst muss der Wert in `FuelRangeLimits` liegen. */
    suspend fun setFuelRangeFullKm(km: Int) = fuel.setRangeFullKm(km)

    /** Seit dem letzten Zuruecksetzen gefahrene Kilometer (GPS). **Wirft bei einem E/A-Fehler** statt 0 zu melden (s. [FuelPreferences.kmSinceFill]). */
    val fuelKmSinceFill: Flow<Float> = fuel.kmSinceFill

    suspend fun setFuelKmSinceFill(km: Float) = fuel.setKmSinceFill(km)

    /** Reserve der Tankanzeige in ganzen km Restreichweite; **0 = aus**. */
    val fuelReserveKm: Flow<Int> = fuel.reserveKm

    /** [km] = 0 schaltet die Reserve aus; sonst muss der Wert in `FuelReserveLimits` liegen. */
    suspend fun setFuelReserveKm(km: Int) = fuel.setReserveKm(km)

    /** Tankinhalt in Zehntelliter (200 = 20,0 l); **0 = nicht festgelegt** (s. [FuelPreferences.tankCapacityDl]). */
    val fuelTankCapacityDl: Flow<Int> = fuel.tankCapacityDl

    /** [dl] = 0 loescht den Tankinhalt; sonst muss der Wert in `FuelCapacityLimits` liegen. */
    suspend fun setFuelTankCapacityDl(dl: Int) = fuel.setTankCapacityDl(dl)

    /** Die zuletzt aus dem Logbuch berechnete Reichweite in km, nur ein Cache fuer das erste Bild (s. [FuelPreferences.rangeLearnedKm]); 0 = keiner. */
    val fuelRangeLearnedKm: Flow<Int> = fuel.rangeLearnedKm

    /** [km] = 0 loescht den Cache; sonst muss der Wert in `FuelRangeLimits` liegen. */
    suspend fun setFuelRangeLearnedKm(km: Int) = fuel.setRangeLearnedKm(km)

    // ── OBD-Watchdog (erzwungener Reconnect bei eingefrorenen Sensorwerten) ───

    /** Immer ein Wert aus [OBD_WATCHDOG_TIMEOUT_OPTIONS_SECONDS]: Aeltere Versionen nahmen eine
     *  freie Zahl, die Einstellungen bieten jetzt nur noch die feste Auswahl. Ein gespeicherter
     *  Wert ausserhalb der Liste wird beim LESEN auf die naechste Option gesetzt ([snapToOption]) —
     *  ohne Migration und ohne Zurueckschreiben. Dadurch sehen Watchdog, Pipeline und
     *  Einstellungs-UI immer dieselbe Zahl. */
    val obdWatchdogTimeoutSeconds: Flow<Int> = data.map { prefs ->
        snapToOption(
            prefs[KEY_OBD_WATCHDOG_TIMEOUT_SECONDS] ?: DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS,
            OBD_WATCHDOG_TIMEOUT_OPTIONS_SECONDS
        )
    }.distinctUntilChanged()

    /** Speichert [value] unveraendert — das Einstellungs-UI bietet nur Listenwerte an; ein anderer
     *  Wert wuerde ohnehin beim Lesen auf die naechste Option gesetzt. */
    suspend fun setObdWatchdogTimeoutSeconds(value: Int) {
        dataStore.edit { it[KEY_OBD_WATCHDOG_TIMEOUT_SECONDS] = value }
    }

    // ── Reconnect-Basis-Verzoegerung (Backlog-Cleanup, Sweep 2026-09-28/29) ───

    /** Immer ein Wert aus [RECONNECT_BASE_DELAY_OPTIONS_SECONDS], gleiche Begruendung wie bei
     *  [obdWatchdogTimeoutSeconds]. */
    val reconnectBaseDelaySeconds: Flow<Int> = data.map { prefs ->
        snapToOption(
            prefs[KEY_RECONNECT_BASE_DELAY_SECONDS] ?: DEFAULT_RECONNECT_BASE_DELAY_SECONDS,
            RECONNECT_BASE_DELAY_OPTIONS_SECONDS
        )
    }.distinctUntilChanged()

    suspend fun setReconnectBaseDelaySeconds(value: Int) {
        dataStore.edit { it[KEY_RECONNECT_BASE_DELAY_SECONDS] = value }
    }

    // ── Alarme (Spannung, Kuehlmittel, Fehlercodes unterwegs — s. de.adv990de.obd2.alarm) ───
    // Schluessel, Lesen und Schreiben stehen in [AlarmPreferences] (herausgeloest: diese Datei war auf 461 Zeilen gewachsen); hier nur der unveraenderte oeffentliche Weg.

    private val alarms = AlarmPreferences(dataStore, data)

    /** Alle Alarm-Einstellungen als ein Wert (s. [AlarmPreferences.settings]); ohne gespeicherte Werte gilt `AlarmSettings()` (alle drei Alarme an). */
    val alarmSettings: Flow<AlarmSettings> = alarms.settings

    suspend fun setAlarmVoltageEnabled(enabled: Boolean) = alarms.setVoltageEnabled(enabled)
    suspend fun setAlarmCoolantEnabled(enabled: Boolean) = alarms.setCoolantEnabled(enabled)
    suspend fun setAlarmFaultsEnabled(enabled: Boolean) = alarms.setFaultsEnabled(enabled)

    // Schwellen: Spannung in Zehntelvolt (125 = 12,5 V), darunter kommt ein Hinweis (gelb) bzw. eine Warnung (rot); Kuehlmittel in °C, ab dem ein Hinweis bzw. eine Warnung kommt.
    suspend fun setAlarmVoltageNoticeDeciV(value: Int) = alarms.setVoltageNoticeDeciV(value)
    suspend fun setAlarmVoltageWarningDeciV(value: Int) = alarms.setVoltageWarningDeciV(value)
    suspend fun setAlarmCoolantNoticeC(value: Int) = alarms.setCoolantNoticeC(value)
    suspend fun setAlarmCoolantWarningC(value: Int) = alarms.setCoolantWarningC(value)

    // ── Wartungsintervalle und GPS-Zaehler des Kilometerstands (s. de.adv990de.obd2.logbook, Phase 3) ──
    // Schluessel, Lesen und Schreiben stehen in [MaintenancePreferences]; hier nur der oeffentliche Weg.

    private val maintenance = MaintenancePreferences(dataStore, data, dataStore.data)

    /** Die vom Nutzer festgelegten Wartungsintervalle in km je Art; eine Art ohne Intervall fehlt (es gibt keine Vorgabe). */
    val maintenanceIntervals: Flow<Map<LogType, Int>> = maintenance.intervals

    /** [km] = 0 loescht das Intervall der [type]; sonst muss er in `MaintenanceIntervalLimits` liegen. */
    suspend fun setMaintenanceInterval(type: LogType, km: Int) = maintenance.setInterval(type, km)

    /** Die vom Nutzer festgelegten Zeitintervalle der Wartung in Monaten je Art; eine Art ohne Intervall fehlt (es gibt keine Vorgabe). */
    val maintenanceTimeIntervals: Flow<Map<LogType, Int>> = maintenance.timeIntervals

    /** [months] = 0 loescht das Zeitintervall der [type]; sonst muss er in `MaintenanceIntervalLimits` liegen. */
    suspend fun setMaintenanceTimeInterval(type: LogType, months: Int) = maintenance.setTimeInterval(type, months)

    /** Der Schalter der Wartungserinnerung (Systembenachrichtigung); Standard **aus**. */
    val maintenanceRemindersEnabled: Flow<Boolean> = maintenance.remindersEnabled

    suspend fun setMaintenanceRemindersEnabled(enabled: Boolean) = maintenance.setRemindersEnabled(enabled)

    /** Die zuletzt gemeldete Stufe je Wartungsart (Zustand der Erinnerung, nicht exportiert). */
    val maintenanceReminderMarks: Flow<Map<LogType, DueState>> = maintenance.reminderMarks

    suspend fun setMaintenanceReminderMarks(marks: Map<LogType, DueState>) = maintenance.setReminderMarks(marks)

    /** Der GPS-Zaehler fuer den geschaetzten Kilometerstand; `null`, solange keiner gespeichert ist. **Wirft bei einem E/A-Fehler** statt `null` zu melden (s. [MaintenancePreferences.gpsOdometer]). */
    val gpsOdometer: Flow<GpsOdometer?> = maintenance.gpsOdometer

    suspend fun setGpsOdometer(anchorKm: Int, gpsKm: Float) = maintenance.setGpsOdometer(anchorKm, gpsKm)
}
