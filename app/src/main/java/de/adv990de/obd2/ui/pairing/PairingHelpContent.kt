package de.adv990de.obd2.ui.pairing

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.components.AppTopBar
import de.adv990de.obd2.ui.components.SectionLabel
import de.adv990de.obd2.ui.permission.BluetoothPermissionPrompt
import de.adv990de.obd2.ui.permission.BluetoothPermissionState
import de.adv990de.obd2.ui.theme.PreviewTheme

/** Test-only selectors der Koppelhilfe. */
internal const val PAIRING_HELP_TEST_TAG = "pairing_help"
internal const val PAIRING_HELP_BT_SETTINGS_TEST_TAG = "pairing_help_bt_settings"
internal const val PAIRING_HELP_OPEN_FAILED_TEST_TAG = "pairing_help_open_failed"
internal const val PAIRING_HELP_LIMITS_TEST_TAG = "pairing_help_limits"

/** Test-Tag eines Schritts (`pairing_help_step_1` …) und seiner Nummer (`pairing_help_step_number_1` …). */
internal fun pairingStepTestTag(number: Int) = "pairing_help_step_$number"
internal fun pairingStepNumberTestTag(number: Int) = "pairing_help_step_number_$number"

/** Ein Schritt der Koppelhilfe: Titel und Text als Ressourcen. */
internal class PairingStep(@StringRes val titleRes: Int, @StringRes val bodyRes: Int)

/** Die fuenf Schritte in der Reihenfolge der Seite (die Nummer ergibt sich aus der Stelle). */
internal val PAIRING_STEPS: List<PairingStep> = listOf(
    PairingStep(R.string.pairing_step_1_title, R.string.pairing_step_1_body),
    PairingStep(R.string.pairing_step_2_title, R.string.pairing_step_2_body),
    PairingStep(R.string.pairing_step_3_title, R.string.pairing_step_3_body),
    PairingStep(R.string.pairing_step_4_title, R.string.pairing_step_4_body),
    PairingStep(R.string.pairing_step_5_title, R.string.pairing_step_5_body),
)

private const val STEP_PAIR_IN_ANDROID = 2
private const val STEP_ALLOW_BLUETOOTH = 3

/**
 * Die Koppelhilfe: eine eigene scrollbare Seite (kein Dialog) mit fuenf kurzen Schritten und den ehrlichen Grenzen. Zustandslos bis auf [permission] (der gemeinsame Stand der
 * Bluetooth-Berechtigung): der Berechtigungsknopf steht in Schritt 3 und nur, solange sie fehlt — er kommt ganz aus [BluetoothPermissionPrompt], das sich bei erteilter Berechtigung
 * selbst ausblendet. Schritt 2 traegt den Knopf in die Bluetooth-Einstellungen von Android; ging das Oeffnen schief ([openFailed]), steht der Satz darunter.
 *
 * [onOpenAppSettings] ist der Weg in die App-Einstellungen des Berechtigungsbausteins nach einer Ablehnung.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairingHelpContent(
    permission: BluetoothPermissionState,
    onOpenBluetoothSettings: () -> Unit,
    onGrant: () -> Unit,
    onBack: () -> Unit,
    onOpenAppSettings: () -> Unit = {},
    openFailed: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = { Text(stringResource(R.string.pairing_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back_desc))
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag(PAIRING_HELP_TEST_TAG),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.pairing_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PAIRING_STEPS.forEachIndexed { index, step ->
                val number = index + 1
                PairingStepRow(number, step) {
                    when (number) {
                        STEP_PAIR_IN_ANDROID -> {
                            // 56 dp: handschuhtauglich (CLAUDE.md, Design-Prinzip 4).
                            Button(
                                onClick = onOpenBluetoothSettings,
                                modifier = Modifier.heightIn(min = 56.dp).testTag(PAIRING_HELP_BT_SETTINGS_TEST_TAG),
                            ) { Text(stringResource(R.string.pairing_open_bluetooth_settings)) }
                            if (openFailed) {
                                Text(
                                    stringResource(R.string.pairing_open_failed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag(PAIRING_HELP_OPEN_FAILED_TEST_TAG),
                                )
                            }
                        }
                        // Der Baustein blendet sich bei erteilter Berechtigung selbst aus.
                        STEP_ALLOW_BLUETOOTH -> BluetoothPermissionPrompt(
                            state = permission,
                            onGrant = onGrant,
                            onOpenSettings = onOpenAppSettings,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().testTag(PAIRING_HELP_LIMITS_TEST_TAG),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionLabel(stringResource(R.string.pairing_limits_title), modifier = Modifier.semantics { heading() })
                for (res in listOf(
                    R.string.pairing_limit_classic,
                    R.string.pairing_limit_standard,
                    R.string.pairing_limit_tested,
                    R.string.pairing_limit_report,
                )) {
                    Text("• " + stringResource(res), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Ein nummerierter Schritt: Nummer links, Titel und Text rechts, darunter [extra] (Knopf oder Hinweis des Schritts). */
@Composable
private fun PairingStepRow(number: Int, step: PairingStep, extra: @Composable () -> Unit) {
    val numberDescription = stringResource(R.string.pairing_step_number_desc, number)
    Row(
        modifier = Modifier.fillMaxWidth().testTag(pairingStepTestTag(number)),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
            Box(
                modifier = Modifier.size(32.dp).semantics { contentDescription = numberDescription },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    number.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag(pairingStepNumberTestTag(number)),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(step.titleRes), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(step.bodyRes), style = MaterialTheme.typography.bodyMedium)
            extra()
        }
    }
}

// region — Previews

@Composable
private fun PairingHelpPreviewContent(permissionGranted: Boolean, openFailed: Boolean) {
    val state = remember { BluetoothPermissionState { permissionGranted } }
    PairingHelpContent(
        permission = state,
        onOpenBluetoothSettings = {},
        onGrant = {},
        onBack = {},
        openFailed = openFailed,
    )
}

@Preview(name = "PairingHelp · permission missing (light)", showBackground = true, heightDp = 1500)
@Composable
private fun PreviewPairingHelpMissingLight() {
    PreviewTheme(dark = false) { PairingHelpPreviewContent(permissionGranted = false, openFailed = false) }
}

@Preview(name = "PairingHelp · permission granted, settings failed (dark)", showBackground = true, heightDp = 1500)
@Composable
private fun PreviewPairingHelpGrantedDark() {
    PreviewTheme(dark = true) { PairingHelpPreviewContent(permissionGranted = true, openFailed = true) }
}

// endregion
