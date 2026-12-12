package de.adv990de.obd2.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.ui.components.AppTopBar
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.components.EmptyState
import de.adv990de.obd2.ui.theme.PreviewTheme

/** How long the row a search hit jumped to stays highlighted. */
internal const val SEARCH_HIGHLIGHT_MS = 2000L

/**
 * The search as the host content sees it: whether it is open, the query, the results and the five ways to act on it.
 * [Inactive] is the closed search with no-op callbacks (previews and tests of the content that do not use the search).
 */
internal class SettingsSearchControls(
    val active: Boolean,
    val query: String,
    val results: List<ResolvedSettingsEntry>,
    val onOpen: () -> Unit,
    val onClose: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onHit: (ResolvedSettingsEntry) -> Unit,
) {
    companion object {
        val Inactive = SettingsSearchControls(active = false, query = "", results = emptyList(), onOpen = {}, onClose = {}, onQueryChange = {}, onHit = {})
    }
}

/**
 * A request to scroll the detail list to a row: a fresh instance for every search hit (compared by identity, so a second hit on the same row scrolls again);
 * the list answers with `onScrollHandled`, so a later layout change does not scroll once more.
 */
internal class SettingsScrollRequest(val rowId: String)

/**
 * The index entries in the device language. The crash reporting entry is left out in a build without crash reporting (its row does not exist there).
 * [text] resolves a string resource; passing it in keeps this function free of Android classes.
 */
internal fun resolveSettingsIndex(crashReportingAvailable: Boolean, text: (Int) -> String): List<ResolvedSettingsEntry> =
    SETTINGS_INDEX
        .filter { crashReportingAvailable || !it.requiresCrashReporting }
        .map { ResolvedSettingsEntry(it, title = text(it.titleRes), summary = it.summaryRes?.let(text).orEmpty(), categoryTitle = text(it.category.titleRes)) }

/** The magnifier that opens the search, an action of the host's top bar. */
@Composable
internal fun SettingsSearchButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.testTag(SETTINGS_SEARCH_BUTTON_TEST_TAG)) {
        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.settings_search_cd))
    }
}

/**
 * The top bar in search mode: back arrow (ends the search), the text field with its hint, a clear button while there is text.
 * The field takes the focus (and with it the soft keyboard) as soon as the bar appears; a preview passes `autoFocus = false`: a keyboard that
 * rises in the window of a render test makes the real window lay out while the test drives the composition (crashed the device suite in landscape).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSearchTopBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit, autoFocus: Boolean = true) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { if (autoFocus) focusRequester.requestFocus() }
    AppTopBar(
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_search_close_cd))
            }
        },
        title = {
            TextField(
                value = query,
                onValueChange = { onQueryChange(it.take(MAX_SEARCH_QUERY_CHARS)) },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).testTag(SETTINGS_SEARCH_FIELD_TEST_TAG),
                placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.testTag(SETTINGS_SEARCH_CLEAR_TEST_TAG)) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.settings_search_clear_cd))
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        },
    )
}

/**
 * The results replace the content while the search is open: nothing before the first character, the hint when nothing matches, else one row per hit.
 * A hit is title plus one line „category · description“, at least 64 dp high, one node for TalkBack. The list gives way to the keyboard ([imePadding]).
 */
@Composable
internal fun SettingsSearchResults(
    query: String,
    results: List<ResolvedSettingsEntry>,
    onHit: (ResolvedSettingsEntry) -> Unit,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    when {
        results.isNotEmpty() -> {
            LazyColumn(
                modifier = modifier.fillMaxSize().imePadding().testTag(SETTINGS_SEARCH_RESULTS_TEST_TAG),
                contentPadding = PaddingValues(top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 16.dp),
            ) {
                items(results, key = { it.entry.titleRes }) { hit ->
                    SettingsSearchHitRow(
                        title = hit.title,
                        // The line under the title: the category, plus the description when the entry has one.
                        line = if (hit.summary.isBlank()) hit.categoryTitle else stringResource(R.string.settings_search_result_line, hit.categoryTitle, hit.summary),
                        onClick = {
                            keyboard?.hide()
                            onHit(hit)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        query.isNotBlank() -> EmptyState(
            icon = Icons.Default.Search,
            text = stringResource(R.string.settings_search_no_results),
            modifier = modifier.padding(top = padding.calculateTopPadding()).imePadding().testTag(SETTINGS_SEARCH_NO_RESULTS_TEST_TAG),
        )
    }
}

@Composable
private fun SettingsSearchHitRow(title: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .testTag(SETTINGS_SEARCH_HIT_TEST_TAG)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = SettingsRowMinHeight)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SearchPreviewContent() {
    val previewHits = listOf(
        ResolvedSettingsEntry(SETTINGS_INDEX.first { it.rowId == "connection.paired_devices_title" }, "Gekoppelte Geräte", "", "Verbindung"),
        ResolvedSettingsEntry(
            SETTINGS_INDEX.first { it.rowId == "display.imperial_units" }, "Imperiale Einheiten",
            "Meilen, Fahrenheit und Gallonen statt Kilometer und Liter", "Dashboard & Anzeige",
        ),
    )
    Column {
        SettingsSearchTopBar(query = "ein", onQueryChange = {}, onClose = {}, autoFocus = false)
        SettingsSearchResults(query = "ein", results = previewHits, onHit = {}, padding = PaddingValues())
    }
}

@Preview(name = "Settings search · light", showBackground = true, widthDp = 360, heightDp = 420)
@Composable
private fun PreviewSettingsSearchLight() {
    PreviewTheme(dark = false) { SearchPreviewContent() }
}

@Preview(name = "Settings search · dark", showBackground = true, widthDp = 360, heightDp = 420)
@Composable
private fun PreviewSettingsSearchDark() {
    PreviewTheme(dark = true) { SearchPreviewContent() }
}
