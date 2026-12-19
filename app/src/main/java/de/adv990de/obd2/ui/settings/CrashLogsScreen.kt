package de.adv990de.obd2.ui.settings

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import de.adv990de.obd2.R
import de.adv990de.obd2.crash.crashLogTimeMillis
import de.adv990de.obd2.ui.components.AppTopBar
import de.adv990de.obd2.ui.components.ConfirmDeleteDialog
import de.adv990de.obd2.ui.components.UndoSnackbarEffect
import de.adv990de.obd2.ui.components.shareText
import de.adv990de.obd2.ui.formatDateTimeSeconds
import de.adv990de.obd2.ui.navigation.rememberClosePage
import kotlinx.coroutines.launch

/** Das Formular fuer Absturzberichte im oeffentlichen Repository; der Bericht steht nicht in der Adresse (Laenge, Datenschutz), der Nutzer fuegt ihn ein. */
internal const val CRASH_ISSUE_FORM_URL = "https://github.com/tomjanke/adv990de_obd2_dashboard/issues/new?template=crash_report.yml"

/**
 * Einstellungen → Info & Wartung → „Absturzberichte“: die gespeicherten Berichte der letzten Abstuerze (Liste, ein Bericht, Teilen, Kopieren, Loeschen). Liste und Bericht
 * sind eine Route; der geoeffnete Bericht ist Zustand der Seite (ueberlebt eine Drehung), „Zurueck“ schliesst erst ihn. Es wird nichts gesendet: der Text verlaesst das
 * Geraet nur, wenn der Nutzer ihn teilt oder kopiert.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrashLogsScreen(navController: NavController, vm: CrashLogsViewModel = hiltViewModel()) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val undoBatchId by vm.undoBatchId.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmClearAll by rememberSaveable { mutableStateOf(false) }
    val closePage = rememberClosePage(navController)

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val shareTitle = stringResource(R.string.crash_logs_title)
    val copiedMessage = stringResource(R.string.crash_logs_copied)
    val shareFailedMessage = stringResource(R.string.crash_logs_share_failed)
    val issueCopiedMessage = stringResource(R.string.crash_logs_issue_copied)
    val issueFailedMessage = stringResource(R.string.crash_logs_issue_failed)

    // Die Berichte gelten als gesehen, sobald die Seite verlassen wird (bis dahin zeigt die Liste die Marke "Neu").
    DisposableEffect(Unit) { onDispose { vm.markAllSeen() } }
    BackHandler(enabled = selected != null) { selected = null }

    UndoSnackbarEffect(
        batchId = undoBatchId,
        message = stringResource(R.string.crash_logs_deleted),
        undoLabel = stringResource(R.string.undo),
        snackbarHostState = snackbarHostState,
        onUndo = vm::undo,
    )

    val current = selected
    // Der Text eines geoeffneten Berichts wird gelesen (Datei plus Auszug des App-Logs); ein inzwischen geloeschter Bericht ist "weg", kein Absturz.
    val load by produceState<CrashLogLoad>(CrashLogLoad.Loading, current) {
        value = if (current == null) CrashLogLoad.Loading else vm.report(current)?.let { CrashLogLoad.Ready(it) } ?: CrashLogLoad.Missing
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = {
                    Text(
                        if (current != null) crashLogTimeMillis(current)?.let(::formatDateTimeSeconds) ?: stringResource(R.string.crash_logs_title)
                        else stringResource(R.string.crash_logs_title)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (current != null) selected = null else closePage() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back_desc))
                    }
                },
                actions = {
                    if (current != null) {
                        IconButton(
                            onClick = { vm.delete(current); selected = null },
                            modifier = Modifier.size(56.dp).testTag(CRASH_LOG_DELETE_OPEN_TEST_TAG),
                        ) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.crash_logs_delete_one)) }
                    } else {
                        IconButton(
                            onClick = { confirmClearAll = true },
                            enabled = !rows.isNullOrEmpty(),
                            modifier = Modifier.size(56.dp).testTag(CRASH_LOGS_CLEAR_ALL_TEST_TAG),
                        ) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.crash_logs_delete_all)) }
                    }
                },
            )
        },
    ) { padding ->
        if (current != null) {
            CrashLogDetail(
                load = load,
                modifier = Modifier.padding(padding),
                onShare = { text ->
                    if (!shareText(context, text, shareTitle)) scope.launch { snackbarHostState.showSnackbar(shareFailedMessage) }
                },
                onCopy = { text ->
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(shareTitle, text)))
                        snackbarHostState.showSnackbar(copiedMessage)
                    }
                },
                onIssue = { text ->
                    scope.launch {
                        // Erst kopieren, dann den Browser oeffnen: der Bericht steht nicht in der Adresse, der Nutzer fuegt ihn in das Formular ein.
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(shareTitle, text)))
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, CRASH_ISSUE_FORM_URL.toUri()))
                            snackbarHostState.showSnackbar(issueCopiedMessage)
                        } catch (_: ActivityNotFoundException) {
                            snackbarHostState.showSnackbar(issueFailedMessage)
                        }
                    }
                },
            )
        } else if (rows != null) {
            CrashLogsList(
                rows = rows.orEmpty(),
                onOpen = { selected = it },
                onDelete = vm::delete,
                modifier = Modifier.padding(padding),
            )
        }
    }

    if (confirmClearAll) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.crash_logs_clear_title),
            message = stringResource(R.string.crash_logs_clear_message),
            confirmLabel = stringResource(R.string.delete),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = { confirmClearAll = false; vm.deleteAll() },
            onDismiss = { confirmClearAll = false },
        )
    }
}
