package de.adv990de.obd2.ui.pairing

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import de.adv990de.obd2.ui.navigation.rememberClosePage
import de.adv990de.obd2.ui.permission.openAppSettings
import de.adv990de.obd2.ui.permission.rememberBluetoothPermissionState
import de.adv990de.obd2.ui.permission.rememberPermissionRequester
import de.adv990de.obd2.ui.permission.requestBluetooth

/** Oeffnet die Bluetooth-Einstellungen von Android — dort koppelt der Nutzer den Adapter (Schritt 2 der Koppelhilfe). */
internal fun bluetoothSettingsIntent(): Intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)

/**
 * Startet den ersten Intent aus [intents], fuer den es einen Handler gibt ([start] wirft `ActivityNotFoundException` ohne einen). `true`, wenn einer gestartet wurde;
 * `false`, wenn keiner moeglich war — nie eine Ausnahme (ein exotisches OEM-Image ohne Einstellungs-Handler darf die Seite nicht beenden). Rein bis auf [start].
 */
internal fun startFirstResolvable(intents: List<Intent>, start: (Intent) -> Unit): Boolean {
    for (intent in intents) {
        try {
            start(intent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Kein Handler fuer diesen Intent: der naechste.
        }
    }
    return false
}

/** Bluetooth-Einstellungen, ersatzweise die allgemeinen Einstellungen; `false`, wenn beides nicht ging. */
internal fun Context.openBluetoothSettings(): Boolean =
    startFirstResolvable(listOf(bluetoothSettingsIntent(), Intent(Settings.ACTION_SETTINGS)), ::startActivity)

/** Die Seite „Koppelhilfe“: haengt [PairingHelpContent] an den Stand der Berechtigung, den System-Dialog und die Navigation. */
@Composable
fun PairingHelpScreen(navController: NavController) {
    val context = LocalContext.current
    val permission = rememberBluetoothPermissionState()
    val requester = rememberPermissionRequester()
    var openFailed by rememberSaveable { mutableStateOf(false) }
    PairingHelpContent(
        permission = permission,
        onOpenBluetoothSettings = { openFailed = !context.openBluetoothSettings() },
        onGrant = { requester.requestBluetooth(permission) },
        onBack = rememberClosePage(navController),
        onOpenAppSettings = { context.openAppSettings() },
        openFailed = openFailed,
    )
}
