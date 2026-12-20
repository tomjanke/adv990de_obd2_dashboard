package de.adv990de.obd2.ui.dashboard

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import de.adv990de.obd2.R
import de.adv990de.obd2.obd.PidRegistry
import de.adv990de.obd2.obd.model.SensorValue
import de.adv990de.obd2.ui.components.FuelResetDialog
import de.adv990de.obd2.ui.fuel.FuelGaugeViewModel
import de.adv990de.obd2.ui.navigation.Screen
import de.adv990de.obd2.ui.navigation.openSubPage
import de.adv990de.obd2.ui.permission.rememberLocationPermissionState
import de.adv990de.obd2.ui.settings.DisplaySettingsViewModel
import de.adv990de.obd2.ui.tracks.FadingRoadbookHud
import de.adv990de.obd2.ui.tracks.rememberHudMapLayer
import de.adv990de.obd2.ui.tracks.FollowMenuDialog
import de.adv990de.obd2.ui.tracks.FollowStatusViewModel
import de.adv990de.obd2.ui.tracks.RecordingButton
import de.adv990de.obd2.ui.tracks.StopRecordingDialog
import de.adv990de.obd2.ui.tracks.TracksMessageEffect
import de.adv990de.obd2.ui.tracks.TracksViewModel
import de.adv990de.obd2.ui.tracks.rememberStartRecording
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    navController: NavController,
    vm: DashboardViewModel = hiltViewModel(),
    displayVm: DisplaySettingsViewModel = hiltViewModel(),
    fuelVm: FuelGaugeViewModel = hiltViewModel(),
    tracksVm: TracksViewModel = hiltViewModel(),
    followVm: FollowStatusViewModel = hiltViewModel(),
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val placeholderReadings by vm.placeholderReadings.collectAsStateWithLifecycle()
    val useImperial by displayVm.useImperial.collectAsStateWithLifecycle()
    val useGpsSpeed by displayVm.useGpsSpeed.collectAsStateWithLifecycle()
    val rpmBlinkThreshold by vm.rpmBlinkThreshold.collectAsStateWithLifecycle()
    val rpmDynamicThreshold by vm.rpmDynamicThreshold.collectAsStateWithLifecycle()
    val slotPids by vm.slotPids.collectAsStateWithLifecycle()
    // Die Gelaende-Kachel haengt nicht an der Verbindung zum Fahrzeug (ihre Werte kommen vom Telefon) und rechnet nur, solange dieser Sammler laeuft.
    val terrain by vm.terrain.collectAsStateWithLifecycle()
    // Ohne Adapter zeigt die Geschwindigkeits-Kachel die GPS-Geschwindigkeit des Telefons (nur bei GPS-Schalter an; der Fluss laeuft nur, solange das Dashboard sichtbar ist).
    val offlineGpsSpeedKmh by vm.offlineGpsSpeedKmh.collectAsStateWithLifecycle()
    val availablePids by vm.availablePids.collectAsStateWithLifecycle()
    // Die Alarme (Spannung, Kuehlmittel, neue Fehlercodes) leben so lange wie die Sitzung, nicht wie dieses Bild; das Band zeigt den wichtigsten, "+N" die weiteren.
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    // rememberSaveable (UID-23): eine Drehung mit offener Auswahl schloss sie bisher.
    var pickerSlot: Int? by rememberSaveable { mutableStateOf(null) }
    // Die virtuelle Tankanzeige (null = keine Reichweite hinterlegt, dann gibt es die Zeile nicht) steht NUR hier, nicht in der app-weiten Navigation.
    val fuelGauge by fuelVm.gauge.collectAsStateWithLifecycle()
    var showFuelReset: Boolean by rememberSaveable { mutableStateOf(false) }
    // Vier Zustaende statt verstreuter Einzelabfragen (s. dashboardPhase): Kacheln, Drehzahlbalken und Band
    // zeigen nie widerspruechliches. Nur "Live" zeigt echte Zahlen; sonst "--" bzw. leer (Waiting, Stale,
    // Offline). Der Verbindungs-Punkt haengt weiter am Verbindungsstatus (der Adapter ist ja da).
    val phase = dashboardPhase(state.isConnected, state.awaitingFirstValues, state.isStale)
    val isLive = phase == DashboardPhase.Live
    // Berechtigung fuer die GPS-Kachel (liest bei jedem ON_RESUME neu): bei eingeschaltetem GPS-Speed und
    // fehlender Berechtigung wartet die Kachel nicht auf ein Signal, sondern sagt, was fehlt (B10).
    val locationPermission = rememberLocationPermissionState()
    val gpsPermissionMissing = useGpsSpeed && !locationPermission.fine
    // Streckenaufzeichnung (Tracks): der Knopf neben dem Bluetooth-Symbol. Das Dashboard beobachtet nur den Zustand der Aufzeichnung, nicht die Liste der Tracks; eine
    // abgelehnte oder gescheiterte Aufnahme sagt eine Snackbar (dieselben Texte wie auf der Seite „Tracks“), das Beenden fragt vorher zurueck.
    val recording by tracksVm.recording.collectAsStateWithLifecycle()
    val trackMessage by tracksVm.message.collectAsStateWithLifecycle()
    val startRecording = rememberStartRecording(tracksVm, locationPermission)
    // Nachfahren: das Dashboard zeigt es nur als gruenen Knopf (Dialog: zur Karte oder beenden) und, vor einer bedeutsamen Richtungsaenderung, das Roadbook-HUD. Das HUD sammelt nur, solange das
    // Dashboard sichtbar ist (und startet dann den Ortungsdienst einer laufenden Sitzung); das Alarmband hat Vorrang vor ihm.
    val followInfo by followVm.info.collectAsStateWithLifecycle()
    val roadbookHud by followVm.hud.collectAsStateWithLifecycle()
    val streetName by followVm.street.collectAsStateWithLifecycle()
    // Die Karte der Mini-Karte gibt es nur, solange nachgefahren wird (danach ist die Ablage frei).
    val hudMapLayer = followInfo?.let { rememberHudMapLayer(it.trackId) }
    var followMenu: Boolean by rememberSaveable { mutableStateOf(false) }
    if (followMenu) {
        followInfo?.let { info ->
            FollowMenuDialog(
                info = info,
                onOpenMap = {
                    followMenu = false
                    navController.openSubPage(Screen.TrackFollow.routeFor(info.trackId))
                },
                onStop = {
                    followMenu = false
                    followVm.stop()
                },
                onDismiss = { followMenu = false },
            )
        } ?: run { followMenu = false }
    }
    var stopRecordingConfirmation: Boolean by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    TracksMessageEffect(trackMessage, tracksVm::consumeMessage, snackbarHostState)
    if (stopRecordingConfirmation) {
        StopRecordingDialog(onConfirm = { stopRecordingConfirmation = false; tracksVm.stopRecording() }, onDismiss = { stopRecordingConfirmation = false })
    }
    // Echte Messwerte nur in der Phase "Live" — auch wenn keiner zu einem Slot gehoert (dann zeigt jede Kachel ihren
    // Hinweis, z. B. "Vom Fahrzeug nicht unterstuetzt"). In allen anderen Phasen die Vorschau-Belegung ("--") — mit EINER Ausnahme: in "veraltet" zeigt die
    // Geschwindigkeits-Kachel die GPS-Geschwindigkeit, denn die haengt nicht am Adapter (Entscheidung D3, s. withGpsSpeed) — ebenso ohne Adapter ("nicht verbunden").
    val displayReadings = if (isLive) {
        state.readings
    } else {
        val gpsSpeedKmh = if (phase == DashboardPhase.Offline) offlineGpsSpeedKmh else state.gpsSpeedKmh
        remember(placeholderReadings, phase, gpsSpeedKmh) { placeholderReadings.withGpsSpeed(phase, gpsSpeedKmh) }
    }

    // Keep screen on for as long as the Dashboard screen is visible, connected or not (User-Wunsch
    // 2026-09-29 — vorher nur bei state.isConnected, s. MEMORY.md). DisposableEffect(Unit) statt
    // eines State-Keys: das Flag soll konstant gesetzt bleiben, waehrend dieser Screen komponiert
    // ist, und nur beim Verlassen (onDispose) wieder geloescht werden — nicht mehr reaktiv auf
    // einen sich aendernden Verbindungsstatus.
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = (context as? android.app.Activity)?.window
        window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        // ── RPM demo animation ────────────────────────────────────────────
        // Runs once per app start (DashboardViewModel.consumeDemoSweepOffer), not on every visit of this
        // screen — and only if rpmValue is still 0 after the start delay (engine off / no data).
        // Sweeps 0 → 10 000 → 0 to demonstrate bar fill and threshold blinking — in every connection state,
        // also offline (rpmAlertsEnabled; user request 2026-10-30).
        val rpmDemo = remember { Animatable(0f) }
        val rpmValueRef = rememberUpdatedState(state.rpmValue)
        LaunchedEffect(Unit) {
            delay(400) // allow first ECU readings to arrive before deciding to demo
            // Consume the offer first: it is spent by the first check even if real RPM already arrived,
            // so the sweep is never caught up in the middle of a session.
            val offered = vm.consumeDemoSweepOffer()
            if (offered && shouldStartRpmDemoSweep(rpmValueRef.value)) {
                // EaseOut: bar rises quickly at first, then slows near max — spends more
                // time above the blink threshold, making the gradual speed-up clearly visible.
                rpmDemo.animateTo(10000f, tween(durationMillis = 4000, easing = EaseOut))
                delay(1500) // hold at max so rapid blinking is clearly visible
                rpmDemo.animateTo(0f, tween(durationMillis = 1200, easing = EaseIn))
            }
        }
        // During demo (real rpm still 0): show animated value. Once engine delivers real
        // RPM, switch immediately to the live value regardless of demo state.
        val demoRpm: Float? = if (state.rpmValue < 1f) rpmDemo.value else null
        val displayRpm = demoRpm ?: state.rpmValue
        // Threshold: rpmDisplayThreshold() (RpmBarLogic.kt, pure function, JVM-tested in DashboardComponentsTest.kt).
        // During the start animation only the configured blink limit counts (7000 as fallback when it is 0) —
        // dynamic scaling by engine temperature applies to real RPM only (user request 2026-10-30).
        // Note: not wrapped in remember — rpmDemo.value changes every animation frame and must
        // stay reactive; the arithmetic is cheap.
        val displayThreshold = rpmDisplayThreshold(rpmBlinkThreshold, rpmDynamicThreshold, state.engineTempC, demoRpm)

        // Es gibt keinen Vollbild-Spinner mehr (B23): Er verdeckte die Kacheln, und waren alle Slots mit PIDs belegt, die das
        // Fahrzeug nicht liefert, blieb er fuer immer stehen — ohne Weg zum Slot-Picker. "Warte auf Werte" zeigt jetzt das
        // Band unter dem Drehzahlbalken, die Kacheln bleiben sichtbar und per Long-Press bedienbar.
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        val supportedPidIds by vm.supportedPidIds.collectAsStateWithLifecycle()
        // Slot order is driven by slotPids; always exactly 4 entries.
        val slots: List<SensorValue?> = remember(displayReadings, slotPids) {
            List(4) { i ->
                val pidId = slotPids.getOrElse(i) { "" }
                displayReadings.firstOrNull { it.pid.id == pidId }
            }
        }

        Column(Modifier.fillMaxSize().padding(padding).statusBarsPadding()) {
            // ── RPM bar ───────────────────────────────────────────────
            RpmBar(
                rpm = displayRpm,
                threshold = displayThreshold,
                gear = state.gear,
                isNeutral = state.isNeutral,
                oilBarColor = state.oilBarColor,
                oilBarGreenInMillis = state.oilBarGreenInMillis,
                modifier = Modifier.fillMaxWidth(),
                isLive = isLive,
                alertsEnabled = rpmAlertsEnabled(isLive, demoRpm),
                digitsEnabled = rpmDigitsEnabled(isLive, demoRpm),
                fuel = fuelGauge,
                onFuelResetRequested = { showFuelReset = true },
                isLandscape = isLandscape,
                trailingContent = {
                    RecordingButton(
                        recording,
                        onStart = startRecording,
                        onStopRequest = { stopRecordingConfirmation = true },
                        following = followInfo != null,
                        onFollowMenu = { followMenu = true },
                    )
                    ConnectionIndicator(
                        isConnected = state.isConnected,
                        isReconnecting = state.isReconnecting,
                        hasError = state.error != null,
                        onOpenSettings = {
                            navController.navigate(Screen.Settings.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            )

            // ── Band fuer fehlende Werte ──────────────────────────────
            // Ohne Verbindung zeigt das Dashboard die Slot-Belegung mit "--" statt Zahlen.
            // Das Band sagt, warum: Ein Raster aus Kacheln ohne Werte laesst sonst offen, ob
            // die App nichts misst oder nichts messen kann.
            // Fehlen die Werte bei stehender Verbindung ("eingefroren", "keine aktuellen Werte") oder wird deshalb neu verbunden, ist es das LAUTE Band (56 dp,
            // gelb, grosse Schrift): das schmale Vorschau-Band bemerkte die Nutzerin auf der Fahrt vom 2026-10-24 nicht. Die schmalen Baender bleiben fuer die
            // erwarteten Zustaende ("nicht verbunden", "warte auf Werte").
            val lostBanner = valuesBanner(
                phase, state.valuesLost, state.reconnectCause, state.isReconnecting, state.reconnectAttempt, state.reconnectTotal,
            )
            if (state.isDemo) {
                // Die Demo hat genau ein Band und ersetzt jedes andere: simulierte Zahlen duerfen nie wie die eines Fahrzeugs aussehen.
                DemoBanner(onEnd = vm::endDemoByUser)
            } else if (lostBanner != null) {
                ValuesLostBanner(banner = lostBanner, inline = isLandscape)
            } else when (phase) {
                DashboardPhase.Offline -> {
                    // Waehrend einer Wiederverbindung nennt das Band den Versuch (n/5) statt nur "nicht verbunden".
                    val label = previewBannerLabel(state.isReconnecting, state.reconnectAttempt, state.reconnectTotal)
                    PreviewBanner(
                        modifier = Modifier.fillMaxWidth(),
                        reason = previewBannerReason(state.isConnected, state.isReconnecting, state.error),
                        labelRes = label.res,
                        labelArgs = label.args,
                    )
                }
                // Der Link steht, es kam noch kein Wert (B24): kein "Vorschau · nicht verbunden", das waere falsch.
                DashboardPhase.Waiting -> PreviewBanner(
                    modifier = Modifier.fillMaxWidth(),
                    labelRes = R.string.dashboard_waiting_banner,
                )
                // "Veraltet" hat immer das laute Band (valuesBanner), "live" keines.
                DashboardPhase.Stale, DashboardPhase.Live -> Unit
            }

            // ── Sensor grid ───────────────────────────────────────────
            // Feste Kachelhoehen statt weight(1f): zuvor dehnten sich die Kacheln ueber die
            // gesamte Resthoehe, wodurch Label (oben links) und Wert (unten rechts) mehrere
            // hundert dp auseinanderlagen — bei 0,5 s Blickzeit nicht mehr zuzuordnen.
            // Seit Phase 5 (Kopf 88 dp, keine Tankzeile unten mehr): quer 243 dp, hoch 240 dp als Obergrenzen
            // (TILE_HEIGHT_*, dokumentierte Ausnahme in CLAUDE.md); der Rest bleibt leer. Das Ausblenden
            // des Hauptmenues waehrend der Fahrt gibt seit 2026-09-27 keinen Platz mehr frei
            // (die AmbientStatusRow nimmt exakt dessen Hoehe ein) — die Begruendung beruht
            // allein auf der Querformat-Geometrie. Der zusaetzliche Raum ist bewusster
            // Atemraum zwischen Label und Sparkline/Wert, nicht zusaetzlicher Inhalt — eine
            // zweite Kachel-Reihe waere der groessere Eingriff gewesen.
            val tileHeight = tileHeightFor(isLandscape)
            // Alarmband: ueberlagert die obere Kante des Rasters und verschiebt NICHTS (Entscheidung des Nutzers 2026-10-18; vorher eine eigene Zeile, die den Kacheln Hoehe nahm und im
            // Querformat bis auf 105 dp druecken konnte). Das Band steht nach dem Raster in der Box und liegt damit darueber; das Wertefeld jeder Kachel liegt unterhalb (Test).
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                DashboardSlotGrid(
                    slotPids = slotPids,
                    slots = slots,
                    state = state,
                    terrain = terrain,
                    useImperial = useImperial,
                    supportedPidIds = supportedPidIds,
                    useGpsSpeed = useGpsSpeed,
                    gpsPermissionMissing = gpsPermissionMissing,
                    isLive = isLive,
                    isLandscape = isLandscape,
                    tileHeight = tileHeight,
                    onLongPress = { pickerSlot = it },
                )
                // Das Roadbook-HUD liegt oben auf dem Raster, mittig (Querformat) bzw. ueber die Breite (Hochformat); das Alarmband hat Vorrang.
                FadingRoadbookHud(
                    hud = if (alarms.isEmpty()) roadbookHud else null,
                    compact = false,
                    tall = isLandscape,
                    mapLayer = hudMapLayer,
                    street = streetName,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = if (isLandscape) 4.dp else 8.dp, start = 8.dp, end = 8.dp).then(if (isLandscape) Modifier.width(624.dp) else Modifier.fillMaxWidth()),
                )
                alarms.firstOrNull()?.let { alarm ->
                    AlarmBanner(
                        alarm = alarm,
                        moreCount = alarms.size - 1,
                        onAcknowledge = { vm.acknowledgeAlarm(alarm.kind) },
                        modifier = Modifier.align(Alignment.TopCenter),
                        showValue = alarmBannerShowsValue(phase),
                    )
                }
            }
        }

        fuelGauge?.let { gauge ->
            if (showFuelReset) {
                FuelResetDialog(
                    rangeFullKm = gauge.rangeFullKm,
                    onConfirm = {
                        showFuelReset = false
                        fuelVm.reset()
                    },
                    onDismiss = { showFuelReset = false },
                )
            }
        }

        pickerSlot?.let { slot ->
            SlotPickerSheet(
                currentPidId = slotPids.getOrElse(slot) { "" },
                availablePids = availablePids,
                readings = buildList {
                    addAll(state.readings)
                    if (state.rpmValue > 0f) add(SensorValue(PidRegistry.RPM, state.rpmValue))
                },
                useImperial = useImperial,
                onSelect = { pidId ->
                    vm.setSlotPid(slot, pidId)
                    pickerSlot = null
                },
                onDismiss = { pickerSlot = null }
            )
        }
    }
}
