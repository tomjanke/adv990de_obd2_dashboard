package de.adv990de.obd2.ui.logbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import de.adv990de.obd2.ui.components.AppAlertDialog
import de.adv990de.obd2.R
import de.adv990de.obd2.logbook.LogType
import de.adv990de.obd2.logbook.MaintenanceIntervalInput
import de.adv990de.obd2.logbook.parseMaintenanceInterval
import de.adv990de.obd2.logbook.parseMaintenanceMonths
import de.adv990de.obd2.ui.history.detailContentMinWidth
import de.adv990de.obd2.ui.theme.PreviewTheme
import de.adv990de.obd2.ui.theme.ProvideMinTouchTarget

/** Test tags: die Eingabefelder (Kilometer, Monate) und die Schaltflaeche "Speichern" des Dialogs. */
internal const val INTERVAL_FIELD_TEST_TAG = "logbook_interval_field"
internal const val INTERVAL_MONTHS_FIELD_TEST_TAG = "logbook_interval_months_field"
internal const val INTERVAL_SAVE_TEST_TAG = "logbook_interval_save"

/** Ab dieser Fensterbreite stehen Kilometer- und Monatsfeld nebeneinander (dort hat der Dialog mindestens 400 dp Inhaltsbreite, je Feld bleiben ~190 dp); schmaler stehen sie untereinander. */
private val SIDE_BY_SIDE_MIN_WINDOW_WIDTH = 496.dp

/** Hoechstens so viele Ziffern nimmt das Kilometerfeld an ([de.adv990de.obd2.logbook.MaintenanceIntervalLimits.MAX_KM] hat sechs). */
private const val MAX_INPUT_DIGITS = 6

/** Hoechstens so viele Ziffern nimmt das Monatsfeld an ([de.adv990de.obd2.logbook.MaintenanceIntervalLimits.MAX_MONTHS] = 120 hat drei). */
private const val MAX_MONTHS_INPUT_DIGITS = 3

/**
 * Das Intervall einer Wartungsart festlegen, in ganzen Kilometern **und/oder** ganzen Monaten ([de.adv990de.obd2.logbook.MaintenanceIntervalLimits]); [initialKm] und [initialMonths] sind die
 * gespeicherten Werte (`null` = keiner). Beide Felder sind optional und nehmen nur Ziffern an; "Speichern" ist nur frei, wenn jedes Feld gueltig oder leer ist (ein leeres Feld loescht sein
 * Intervall, [onSave] bekommt dann 0 an seiner Stelle), sonst steht der Hinweis in `error`-Farbe da. Ein Dialog ist ein eigenes Fenster: die 56-dp-Regel gilt in den Slots nur mit
 * [ProvideMinTouchTarget]. "Weiter" der Tastatur springt vom Kilometer- zum Monatsfeld, "Fertig" im Monatsfeld speichert bei gueltiger Eingabe (im Querformat verdeckt die Tastatur sonst die
 * Schaltflaechen).
 */
@Composable
internal fun MaintenanceIntervalDialog(
    type: LogType,
    initialKm: Int?,
    initialMonths: Int?,
    onSave: (km: Int, months: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var kmText by rememberSaveable { mutableStateOf(initialKm?.toString().orEmpty()) }
    var monthsText by rememberSaveable { mutableStateOf(initialMonths?.toString().orEmpty()) }
    val kmInput = parseMaintenanceInterval(kmText)
    // parseMaintenanceMonths liefert denselben Typ: sein Feld "km" traegt hier die Monate.
    val monthsInput = parseMaintenanceMonths(monthsText)
    val kmInvalid = kmInput is MaintenanceIntervalInput.Invalid
    val monthsInvalid = monthsInput is MaintenanceIntervalInput.Invalid
    val km = (kmInput as? MaintenanceIntervalInput.Valid)?.km ?: 0
    val months = (monthsInput as? MaintenanceIntervalInput.Valid)?.km ?: 0
    val canSave = !kmInvalid && !monthsInvalid
    // Breite: das Dialogfenster der Plattform ist im Querformat nur ~273 dp breit; mit zwei Feldern samt Hilfetext untereinander ragte das Monatsfeld unter den Rand und der Text musste
    // scrollen. Ohne die Plattformbreite bestimmt der Inhalt die Breite (mindestens [detailContentMinWidth], wie bei den Fahrt-Details), und in einem breiten Fenster stehen die beiden
    // Felder nebeneinander. Die Fensterbreite wird hier gelesen, in der Komposition des Aufrufers, nicht im Slot des Dialogs (dort waere es das Dialogfenster selbst).
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val contentMinWidth = detailContentMinWidth(windowWidth)
    val sideBySide = windowWidth >= SIDE_BY_SIDE_MIN_WINDOW_WIDTH
    val kmField: @Composable (Modifier) -> Unit = { fieldModifier ->
        OutlinedTextField(
            value = kmText,
            onValueChange = { kmText = it.filter { c -> c in '0'..'9' }.take(MAX_INPUT_DIGITS) },
            label = { Text(stringResource(R.string.logbook_interval_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            isError = kmInvalid,
            supportingText = {
                if (kmInvalid) Text(stringResource(R.string.logbook_interval_error), color = MaterialTheme.colorScheme.error)
                else Text(stringResource(R.string.logbook_interval_help))
            },
            modifier = fieldModifier.testTag(INTERVAL_FIELD_TEST_TAG),
        )
    }
    val monthsField: @Composable (Modifier) -> Unit = { fieldModifier ->
        OutlinedTextField(
            value = monthsText,
            onValueChange = { monthsText = it.filter { c -> c in '0'..'9' }.take(MAX_MONTHS_INPUT_DIGITS) },
            label = { Text(stringResource(R.string.logbook_interval_months_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (canSave) onSave(km, months) }),
            isError = monthsInvalid,
            supportingText = {
                if (monthsInvalid) Text(stringResource(R.string.logbook_interval_months_error), color = MaterialTheme.colorScheme.error)
                else Text(stringResource(R.string.logbook_interval_months_help))
            },
            modifier = fieldModifier.testTag(INTERVAL_MONTHS_FIELD_TEST_TAG),
        )
    }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text(stringResource(R.string.logbook_interval_title, stringResource(type.labelRes()))) },
        text = {
            if (sideBySide) {
                // Die Reihenfolge der Felder bleibt die der Tastatur: Kilometer, dann Monate ("Weiter").
                Row(Modifier.widthIn(min = contentMinWidth), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    kmField(Modifier.weight(1f))
                    monthsField(Modifier.weight(1f))
                }
            } else {
                Column(Modifier.widthIn(min = contentMinWidth), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    kmField(Modifier.fillMaxWidth())
                    monthsField(Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            ProvideMinTouchTarget {
                TextButton(enabled = canSave, onClick = { onSave(km, months) }, modifier = Modifier.testTag(INTERVAL_SAVE_TEST_TAG)) { Text(stringResource(R.string.logbook_save)) }
            }
        },
        dismissButton = { ProvideMinTouchTarget { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } } },
    )
}

// region — Previews

@Preview(name = "Maintenance interval dialog (light)")
@Composable
private fun PreviewMaintenanceIntervalDialogLight() {
    PreviewTheme(dark = false) { MaintenanceIntervalDialog(LogType.CHAIN_SMALL, initialKm = 1_000, initialMonths = 6, onSave = { _, _ -> }, onDismiss = {}) }
}

@Preview(name = "Maintenance interval dialog (dark)")
@Composable
private fun PreviewMaintenanceIntervalDialogDark() {
    PreviewTheme(dark = true) { MaintenanceIntervalDialog(LogType.SERVICE_LARGE, initialKm = null, initialMonths = 24, onSave = { _, _ -> }, onDismiss = {}) }
}

// endregion
