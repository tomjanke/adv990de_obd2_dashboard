package de.adv990de.obd2.ui.permission

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.theme.PreviewTheme

/** Test-only selectors des Berechtigungshinweises. */
internal const val BLUETOOTH_PROMPT_TEST_TAG = "bluetooth_permission_prompt"
internal const val BLUETOOTH_PROMPT_GRANT_TEST_TAG = "bluetooth_permission_grant"
internal const val BLUETOOTH_PROMPT_SETTINGS_TEST_TAG = "bluetooth_permission_settings"

/**
 * Der Stand der Bluetooth-Berechtigung als Compose-Zustand — die Grundlage fuer jede Stelle, die einen Adapter braucht (Einstellungen → Verbindung, spaeter Koppelhilfe und Willkommensbildschirm).
 *
 * Eine Berechtigung kann sich AUSSERHALB der App aendern (in den Systemeinstellungen erteilt oder entzogen): [rememberBluetoothPermissionState] liest bei jedem `ON_RESUME` neu
 * ([refresh], wie `rememberLocationPermissionState`); wer selbst einen Dialog startet, ruft [onRequestResult] mit dem Ergebnis. [requestDenied] merkt sich, dass eine Anfrage OHNE Erteilung
 * endete — dann zeigt der Hinweis den Weg in die App-Einstellungen (nach zweimaligem Ablehnen zeigt Android den Dialog nicht mehr, der Erteilen-Knopf liefe ins Leere).
 * Ein Nutzer, der frueher abgelehnt hatte, sieht den Settings-Knopf also nach dem ersten Tipp auf „Berechtigung erteilen“.
 */
@Stable
class BluetoothPermissionState internal constructor(private val read: () -> Boolean) {
    var granted by mutableStateOf(read())
        private set
    var requestDenied by mutableStateOf(false)
        private set

    /** Liest den Stand des Systems neu (`ON_RESUME`). Eine Erteilung ausserhalb der App hebt die Ablehnung auf. */
    fun refresh() {
        granted = read()
        if (granted) requestDenied = false
    }

    /** Das System hat die Anfrage beantwortet: Erteilung oder Ablehnung. */
    fun onRequestResult() {
        granted = read()
        requestDenied = !granted
    }
}

@Composable
fun rememberBluetoothPermissionState(): BluetoothPermissionState {
    val context = LocalContext.current
    val state = remember(context) { BluetoothPermissionState { allRequiredGranted(isGranted = context::isPermissionGranted) } }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) state.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return state
}

/**
 * Die Naht zum System-Dialog: Tests ersetzen sie (ein Entzug der Berechtigung im Test beendet den Testprozess, der echte Dialog ist nicht bedienbar).
 * [onResult] wird aufgerufen, wenn das System geantwortet hat (auch bei Ablehnung).
 */
fun interface PermissionRequester {
    fun request(permissions: Array<String>, onResult: () -> Unit)
}

/** Der echte Anforderer ueber den Activity-Result-Weg. Eine Anfrage laeuft zugleich; die Antwort ruft den zuletzt uebergebenen Rueckruf. */
@Composable
fun rememberPermissionRequester(): PermissionRequester {
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val callback = pending
        pending = null
        callback?.invoke()
    }
    return remember(launcher) {
        PermissionRequester { permissions, onResult ->
            pending = onResult
            launcher.launch(permissions)
        }
    }
}

/**
 * Fragt Bluetooth UND die Benachrichtigungen in einem Aufruf ([requestedPermissions]) — beim ersten Verbinden und im Hinweis. Merkt sich, dass in diesem Prozess nach den Benachrichtigungen
 * gefragt wurde ([NotificationPromptMemory]) und gibt das Ergebnis an [state] weiter.
 */
internal fun PermissionRequester.requestBluetooth(state: BluetoothPermissionState, onGranted: () -> Unit = {}) {
    NotificationPromptMemory.askedThisProcess = true
    request(requestedPermissions()) {
        state.onRequestResult()
        if (state.granted) onGranted()
    }
}

/** Oeffnet die App-Einstellungen; ohne Handler (exotisches OEM-Image) bleibt der Hinweistext stehen. */
internal fun Context.openAppSettings() {
    try {
        startActivity(appSettingsIntent(packageName))
    } catch (_: ActivityNotFoundException) {
        // Kein Einstellungs-Handler: nichts zu tun.
    }
}

/**
 * Der Hinweis „Bluetooth-Berechtigung fehlt“ mit dem Weg, sie zu erteilen — erklaerender Text, Knopf „Berechtigung erteilen“ (56 dp, handschuhtauglich) und, nachdem eine Anfrage
 * ohne Erteilung endete, der Knopf in die App-Einstellungen. Zeigt nichts, wenn die Berechtigung erteilt ist. Zustandslos bis auf [state]; die Aktionen kommen vom Aufrufer
 * (Einstellungen → Verbindung, spaeter Koppelhilfe und Willkommensbildschirm teilen sich diesen Baustein).
 */
@Composable
fun BluetoothPermissionPrompt(
    state: BluetoothPermissionState,
    onGrant: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.granted) return
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag(BLUETOOTH_PROMPT_TEST_TAG),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.permission_bt_title), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.permission_bt_rationale), style = MaterialTheme.typography.bodyMedium)
        Text(
            stringResource(R.string.permission_bt_optional_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // 56 dp: handschuhtauglich (CLAUDE.md, Design-Prinzip 4) — der M3-Standard waere 40 dp.
        Button(onClick = onGrant, modifier = Modifier.heightIn(min = 56.dp).testTag(BLUETOOTH_PROMPT_GRANT_TEST_TAG)) {
            Text(stringResource(R.string.permission_grant))
        }
        if (state.requestDenied) {
            Text(
                stringResource(R.string.permission_settings_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 56.dp).testTag(BLUETOOTH_PROMPT_SETTINGS_TEST_TAG)) {
                Text(stringResource(R.string.permission_open_settings))
            }
        }
    }
}

// region — Previews

@Composable
private fun BluetoothPermissionPromptPreviewContent(denied: Boolean) {
    val state = remember { BluetoothPermissionState { false }.also { if (denied) it.onRequestResult() } }
    BluetoothPermissionPrompt(state = state, onGrant = {}, onOpenSettings = {})
}

@Preview(name = "BluetoothPermissionPrompt · first ask (light)", showBackground = true)
@Composable
private fun PreviewBluetoothPermissionPromptLight() {
    PreviewTheme(dark = false) { BluetoothPermissionPromptPreviewContent(denied = false) }
}

@Preview(name = "BluetoothPermissionPrompt · after a denial (dark)", showBackground = true)
@Composable
private fun PreviewBluetoothPermissionPromptDark() {
    PreviewTheme(dark = true) { BluetoothPermissionPromptPreviewContent(denied = true) }
}

// endregion
