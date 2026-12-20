package de.adv990de.obd2.ui.vehicleinfo

import android.content.ClipData
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import de.adv990de.obd2.ui.components.AppHorizontalDivider
import de.adv990de.obd2.ui.components.shareText
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import de.adv990de.obd2.ui.components.AppTopBar
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.components.DemoUnavailableNote
import de.adv990de.obd2.ui.components.LiveValueText
import androidx.compose.foundation.layout.fillMaxWidth
import de.adv990de.obd2.ui.theme.asLiveValue

/**
 * Der Bereich "Info" des Reiters "Fahrzeug" (vorher eine Unterseite der Einstellungen): die FIN aus dem Steuergeraet und darunter der
 * Verbindungsbericht ([ConnectionReportSection]). Kein Zurueckpfeil — der Umschalter des Hosts ([header]) steht ueber dem Inhalt und scrollt nicht mit.
 * [navController] bleibt im Aufruf, damit alle Bereiche dieselbe Form haben.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleInfoScreen(
    @Suppress("UNUSED_PARAMETER") navController: NavController,
    header: @Composable () -> Unit = {},
    vm: VehicleInfoViewModel = hiltViewModel(),
    reportVm: ConnectionReportViewModel = hiltViewModel(),
) {
    val vin by vm.vin.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val isLoading by vm.isLoading.collectAsStateWithLifecycle()
    val isConnected by vm.isConnected.collectAsStateWithLifecycle()
    val demo by vm.demo.collectAsStateWithLifecycle()
    // Reads when the page opens and again whenever the connection changes: connect -> read, drop -> clear.
    // Without a connection load() reads nothing.
    LaunchedEffect(isConnected) { vm.load() }

    val reportState by reportVm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val shareTitle = stringResource(R.string.connection_report_title)
    val copiedMessage = stringResource(R.string.connection_report_copied)
    val shareFailedMessage = stringResource(R.string.connection_report_share_failed)

    Scaffold(
        topBar = { AppTopBar(title = { Text(stringResource(R.string.vehicle_info_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            header()
            // Der Inhalt scrollt (der Bericht ist lang, im Querformat knapp); der Umschalter darueber bleibt stehen.
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.vehicle_info_label_vin), style = MaterialTheme.typography.labelLarge)
                val currentError = error
                when {
                    // The demo reads nothing from a vehicle; a fixed height because this column scrolls (EmptyState fills what it gets).
                    demo -> DemoUnavailableNote(Modifier.fillMaxWidth().height(160.dp))
                    // Nothing was read — "no VIN available" would claim an answer the vehicle never gave.
                    !isConnected -> Text(
                        stringResource(R.string.not_connected),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    currentError != null -> {
                        Text(currentError.asString(), color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { vm.load() }) { Text(stringResource(R.string.retry)) }
                    }
                    isLoading -> Text(stringResource(R.string.vehicle_info_loading))
                    vin.isNotEmpty() -> LiveValueText(
                        value = vin,
                        style = MaterialTheme.typography.titleLarge.asLiveValue(),
                        color = MaterialTheme.colorScheme.onSurface,
                        animated = true,
                    )
                    else -> Text(stringResource(R.string.vehicle_info_empty))
                }
                AppHorizontalDivider(Modifier.padding(vertical = 8.dp))
                ConnectionReportSection(
                    state = reportState,
                    isConnected = isConnected,
                    isDemo = demo,
                    onCreate = reportVm::create,
                    onClear = reportVm::clear,
                    onShare = { text ->
                        if (!shareText(context, text, shareTitle)) {
                            scope.launch { snackbarHostState.showSnackbar(shareFailedMessage) }
                        }
                    },
                    onCopy = { text ->
                        scope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(shareTitle, text)))
                            snackbarHostState.showSnackbar(copiedMessage)
                        }
                    },
                )
            }
        }
    }
}
