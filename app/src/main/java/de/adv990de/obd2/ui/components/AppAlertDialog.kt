package de.adv990de.obd2.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import de.adv990de.obd2.ui.theme.PreviewTheme
import de.adv990de.obd2.ui.theme.ProvideMinTouchTarget
import de.adv990de.obd2.ui.theme.SquareCorners

/** Rand des Dialogs: 1 dp `outline` (Entscheidung des Nutzers 2026-12-12, Spec Punkt 9). */
private val DIALOG_BORDER_WIDTH = 1.dp

/**
 * Der eine Dialog der App (Cockpit-Pro, Phase 2): ein Material-[AlertDialog] mit eckiger Form ([SquareCorners]) und
 * 1-dp-Rand in `outline` (Material kennt keinen Rand: er sitzt am aeusseren Rahmen des Dialogfensters, der genau so
 * gross ist wie die Flaeche), die 56-dp-Regel fuer Touch-Ziele ([ProvideMinTouchTarget]) wird **einmal hier** in jedem
 * Slot gesetzt, nie am Aufrufer. Titel und Knoepfe stehen fest, der Text scrollt, wenn er das Fenster ueberragen wuerde
 * (Querformat, grosse Schrift) — [scrollableText] = false fuer einen Text, der selbst scrollt oder eine Liste traegt
 * (verschachteltes Scrollen mit unbegrenzter Hoehe waere ein Fehler). Nie `AlertDialog(` direkt aufrufen
 * (`DialogSourceTest`). Dokumentierte M3-Abweichung (CLAUDE.md).
 */
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
    scrollableText: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier.border(BorderStroke(DIALOG_BORDER_WIDTH, MaterialTheme.colorScheme.outline)),
        shape = SquareCorners,
        properties = properties,
        title = title?.let { slot -> { ProvideMinTouchTarget { slot() } } },
        text = text?.let { slot ->
            {
                ProvideMinTouchTarget {
                    if (scrollableText) Column(Modifier.verticalScroll(rememberScrollState())) { slot() } else slot()
                }
            }
        },
        confirmButton = { ProvideMinTouchTarget { confirmButton() } },
        dismissButton = dismissButton?.let { slot -> { ProvideMinTouchTarget { slot() } } },
    )
}

// region — Previews
//
// Ein Dialog ist ein eigenes Fenster: die Vorschau zeigt die Flaeche des Dialogs (Rand, Ecken, Knoepfe) ohne Fenster.

@Composable
private fun AppAlertDialogPreviewContent() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = SquareCorners,
        modifier = Modifier.border(BorderStroke(DIALOG_BORDER_WIDTH, MaterialTheme.colorScheme.outline)),
    ) {
        Column(Modifier.padding(24.dp)) {
            Text("Eintrag löschen?", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Text("Das lässt sich nicht rückgängig machen.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                Row {
                    TextButton(onClick = {}) { Text("Abbrechen") }
                    TextButton(onClick = {}) { Text("Löschen", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

@Preview(name = "AppAlertDialog · light", showBackground = true, widthDp = 360)
@Composable
private fun PreviewAppAlertDialogLight() = PreviewTheme(dark = false) { AppAlertDialogPreviewContent() }

@Preview(name = "AppAlertDialog · dark (blue)", showBackground = true, widthDp = 360)
@Composable
private fun PreviewAppAlertDialogDark() = PreviewTheme(dark = true) { AppAlertDialogPreviewContent() }

// endregion
