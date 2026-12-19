package de.adv990de.obd2.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.components.AppHorizontalDivider
import de.adv990de.obd2.ui.components.EmptyState
import de.adv990de.obd2.ui.components.SwipeToDeleteRow
import de.adv990de.obd2.ui.formatDateTimeSeconds
import de.adv990de.obd2.ui.theme.PreviewTheme
import de.adv990de.obd2.ui.theme.asLiveValue

internal const val CRASH_LOGS_LIST_TEST_TAG = "crash_logs_list"
internal const val CRASH_LOGS_EMPTY_TEST_TAG = "crash_logs_empty"
internal const val CRASH_LOG_TEXT_TEST_TAG = "crash_log_text"
internal const val CRASH_LOG_SHARE_TEST_TAG = "crash_log_share"
internal const val CRASH_LOG_COPY_TEST_TAG = "crash_log_copy"
internal const val CRASH_LOG_ISSUE_TEST_TAG = "crash_log_issue"
internal const val CRASH_LOG_MISSING_TEST_TAG = "crash_log_missing"
internal const val CRASH_LOGS_CLEAR_ALL_TEST_TAG = "crash_logs_clear_all"
internal const val CRASH_LOG_DELETE_ONE_TEST_TAG = "crash_log_delete_one"
internal const val CRASH_LOG_DELETE_OPEN_TEST_TAG = "crash_log_delete_open"

internal fun crashLogRowTag(name: String) = "crash_log_row_$name"

/** Der Zustand des geoeffneten Berichts: wird gelesen, fertig oder inzwischen geloescht. */
internal sealed interface CrashLogLoad {
    data object Loading : CrashLogLoad
    data class Ready(val text: String) : CrashLogLoad
    data object Missing : CrashLogLoad
}

/**
 * Die Liste der Absturzberichte: Datum, erste Zeile der Ausnahme, Marke "Neu"; ein Tipp oeffnet den Bericht, der Papierkorb (56 dp) loescht ihn ohne Rueckfrage
 * (nur Rueckgaengig), das Wischen zum Zeilenende ist nur zusaetzlich (Loesch-Vertrag). Zustandslos.
 */
@Composable
internal fun CrashLogsList(
    rows: List<CrashLogRow>,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (rows.isEmpty()) {
        EmptyState(
            icon = Icons.Default.Delete,
            text = stringResource(R.string.crash_logs_empty),
            modifier = modifier.testTag(CRASH_LOGS_EMPTY_TEST_TAG),
        )
        return
    }
    LazyColumn(modifier.testTag(CRASH_LOGS_LIST_TEST_TAG)) {
        items(rows, key = { it.name }) { row ->
            val deleteLabel = stringResource(R.string.crash_logs_delete_one)
            val openLabel = stringResource(R.string.crash_logs_open)
            SwipeToDeleteRow(onDelete = { onDelete(row.name) }) {
                ListItem(
                    overlineContent = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(formatDateTimeSeconds(row.atMillis))
                            if (row.isNew) {
                                Text(stringResource(R.string.crash_logs_new), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    headlineContent = { Text(row.headline, maxLines = 2, style = MaterialTheme.typography.bodyMedium.asLiveValue()) },
                    trailingContent = {
                        IconButton(
                            onClick = { onDelete(row.name) },
                            modifier = Modifier.size(56.dp).testTag(CRASH_LOG_DELETE_ONE_TEST_TAG),
                        ) { Icon(Icons.Default.Delete, contentDescription = deleteLabel) }
                    },
                    modifier = Modifier
                        .heightIn(min = 64.dp)
                        .testTag(crashLogRowTag(row.name))
                        .clickable(onClickLabel = openLabel) { onOpen(row.name) },
                )
            }
            AppHorizontalDivider()
        }
    }
}

/**
 * Ein geoeffneter Bericht: der ganze Text (Plex Mono, auswaehlbar, bricht um; die Seite scrollt), darunter der Hinweis, was drin steht und was nicht, und die
 * Knoepfe Teilen, Kopieren und "Im Issue-Formular melden". Was geteilt wird, ist genau der angezeigte Text. Zustandslos.
 */
@Composable
internal fun CrashLogDetail(
    load: CrashLogLoad,
    onShare: (String) -> Unit,
    onCopy: (String) -> Unit,
    onIssue: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (load) {
            CrashLogLoad.Loading -> Unit
            CrashLogLoad.Missing -> Text(
                stringResource(R.string.crash_logs_missing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(CRASH_LOG_MISSING_TEST_TAG),
            )
            is CrashLogLoad.Ready -> {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RectangleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SelectionContainer {
                        Text(
                            text = load.text,
                            style = MaterialTheme.typography.bodySmall.asLiveValue(),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp).testTag(CRASH_LOG_TEXT_TEST_TAG),
                        )
                    }
                }
                Text(
                    stringResource(R.string.crash_logs_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onShare(load.text) },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag(CRASH_LOG_SHARE_TEST_TAG),
                    ) { Text(stringResource(R.string.crash_logs_share)) }
                    OutlinedButton(
                        onClick = { onCopy(load.text) },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag(CRASH_LOG_COPY_TEST_TAG),
                    ) { Text(stringResource(R.string.crash_logs_copy)) }
                }
                OutlinedButton(
                    onClick = { onIssue(load.text) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(CRASH_LOG_ISSUE_TEST_TAG),
                ) { Text(stringResource(R.string.crash_logs_issue)) }
            }
        }
    }
}

// region Previews

private val PREVIEW_ROWS = listOf(
    CrashLogRow("crash_20261219T101530000Z.txt", 1_797_675_330_000L, "java.lang.IllegalStateException: Bluetooth adapter is off", isNew = true),
    CrashLogRow("crash_20261217T081502000Z.txt", 1_797_498_902_000L, "java.lang.NullPointerException", isNew = false),
)

private const val PREVIEW_TEXT = """OBD Dashboard crash report
app: 1.60.0
android: 37
phone: Google Pixel 8 Pro
time: 2026-12-19 10:15:30 UTC
process age: 412 s
thread: main
--- exception ---
java.lang.IllegalStateException: Bluetooth adapter is off
    at de.adv990de.obd2.bluetooth.ClassicBtConnection.connect(ClassicBtConnection.kt:41)
--- app log (last 2 lines before the crash) ---
10:15:28 INFO Connecting to OBD adapter
10:15:29 WARN Reconnect attempt 2/5 failed: Timeout
"""

@Composable
private fun CrashLogsListPreviewContent() {
    CrashLogsList(PREVIEW_ROWS, onOpen = {}, onDelete = {})
}

@Composable
private fun CrashLogDetailPreviewContent() {
    CrashLogDetail(CrashLogLoad.Ready(PREVIEW_TEXT), onShare = {}, onCopy = {}, onIssue = {})
}

@Preview(name = "Crash reports · list (light)", showBackground = true)
@Composable
private fun PreviewCrashLogsListLight() {
    PreviewTheme(dark = false) { CrashLogsListPreviewContent() }
}

@Preview(name = "Crash reports · list (dark)", showBackground = true)
@Composable
private fun PreviewCrashLogsListDark() {
    PreviewTheme(dark = true) { CrashLogsListPreviewContent() }
}

@Preview(name = "Crash reports · report (light)", showBackground = true, heightDp = 700)
@Composable
private fun PreviewCrashLogDetailLight() {
    PreviewTheme(dark = false) { CrashLogDetailPreviewContent() }
}

@Preview(name = "Crash reports · report (dark)", showBackground = true, heightDp = 700)
@Composable
private fun PreviewCrashLogDetailDark() {
    PreviewTheme(dark = true) { CrashLogDetailPreviewContent() }
}

@Preview(name = "Crash reports · empty (dark)", showBackground = true, heightDp = 300)
@Composable
private fun PreviewCrashLogsEmptyDark() {
    PreviewTheme(dark = true) { CrashLogsList(emptyList(), onOpen = {}, onDelete = {}) }
}

// endregion
