package de.adv990de.obd2.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.ui.components.AppTopBar
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.UiText
import de.adv990de.obd2.ui.navigation.PAGE_SLIDE_MS
import de.adv990de.obd2.ui.theme.PreviewTheme
import kotlinx.coroutines.delay

/**
 * Die Einstellungsseite als Host: hält den Zustand ([SettingsHostState]) und den der Suche, entscheidet das Layout nach der Fensterbreite und fängt „Zurück“ ab
 * (erst schließt es die Suche, dann im schmalen Layout das Detail). Die Zeilen, die Zustandszeilen und der Verbindungsfehler kommen fertig herein (der
 * [SettingsScreen] baut sie aus seinen ViewModels); [crashReportingAvailable] sagt, ob es die Zeile „Absturzberichte“ gibt (nur dann steht sie im Suchindex);
 * [layoutOverride] ist nur für Tests (Produktion: `null`).
 */
@Composable
internal fun SettingsHost(
    rows: Map<SettingsCategory, List<SettingsRow>>,
    summaries: Map<SettingsCategory, String>,
    connectionError: UiText?,
    initialCategory: SettingsCategory?,
    layoutOverride: SettingsLayout?,
    crashReportingAvailable: Boolean,
    modifier: Modifier = Modifier,
) {
    val state = rememberSettingsHostState(initialCategory)
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var highlightedRowId by rememberSaveable { mutableStateOf<String?>(null) }
    // Zaehlt die Treffer: ein zweiter Sprung zur selben Zeile startet die zwei Sekunden neu.
    var highlightHits by rememberSaveable { mutableIntStateOf(0) }
    var scrollRequest by remember { mutableStateOf<SettingsScrollRequest?>(null) }
    val resources = LocalResources.current
    val index = remember(resources, crashReportingAvailable) { resolveSettingsIndex(crashReportingAvailable) { resources.getString(it) } }
    val results = remember(query, index) { searchSettings(query, index) }
    val endSearch = {
        searchActive = false
        query = ""
    }
    // Die Markierung der Zeile, zu der die Suche gesprungen ist, geht nach zwei Sekunden von selbst.
    LaunchedEffect(highlightedRowId, highlightHits) {
        if (highlightedRowId != null) {
            delay(SEARCH_HIGHLIGHT_MS)
            highlightedRowId = null
        }
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val layout = layoutOverride ?: settingsLayoutFor(maxWidth)
        // Zuerst schliesst "Zurueck" die Suche, dann das Detail, erst dann verlaesst es die Seite.
        BackHandler(enabled = searchActive || (layout == SettingsLayout.Compact && state.detailOpen)) {
            if (searchActive) endSearch() else state.closeDetail()
        }
        SettingsHostContent(
            layout = layout,
            selected = state.selected,
            detailOpen = state.detailOpen,
            rows = rows,
            summaries = summaries,
            connectionError = connectionError,
            onCategoryClick = { state.choose(it, layout) },
            onCloseDetail = state::closeDetail,
            search = SettingsSearchControls(
                active = searchActive,
                query = query,
                results = results,
                onOpen = { searchActive = true },
                onClose = endSearch,
                onQueryChange = { query = it },
                onHit = { hit ->
                    endSearch()
                    state.choose(hit.entry.category, layout)
                    highlightedRowId = hit.entry.rowId
                    highlightHits++
                    scrollRequest = SettingsScrollRequest(hit.entry.rowId)
                },
            ),
            highlightedRowId = highlightedRowId,
            scrollRequest = scrollRequest,
            onScrollHandled = { scrollRequest = null },
        )
    }
}

/**
 * Der zustandslose Rahmen (für Vorschauen und Tests): Kopfleiste und je nach [layout] zwei Spalten oder Liste bzw. Detail.
 * Der Verbindungsfehler steht nur über den Zeilen der Kategorie Verbindung. Bei offener Suche ([SettingsSearchControls.active]) zeigt die Kopfleiste das Suchfeld
 * und die Trefferliste ersetzt den Inhalt; [highlightedRowId] markiert eine Zeile, [scrollRequest] scrollt die Detailliste zu ihr.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsHostContent(
    layout: SettingsLayout,
    selected: SettingsCategory,
    detailOpen: Boolean,
    rows: Map<SettingsCategory, List<SettingsRow>>,
    summaries: Map<SettingsCategory, String>,
    connectionError: UiText?,
    onCategoryClick: (SettingsCategory) -> Unit,
    onCloseDetail: () -> Unit,
    modifier: Modifier = Modifier,
    search: SettingsSearchControls = SettingsSearchControls.Inactive,
    highlightedRowId: String? = null,
    scrollRequest: SettingsScrollRequest? = null,
    onScrollHandled: () -> Unit = {},
) {
    val detailOnly = layout == SettingsLayout.Compact && detailOpen
    // Eine Liste je Kategorie: ihr Zustand (Scrollposition) gehört zur gewählten Kategorie und bleibt über Drehung und Layoutwechsel erhalten.
    val detailListState = key(selected) { rememberLazyListState() }
    Scaffold(
        modifier = modifier.testTag(SETTINGS_HOST_TEST_TAG),
        topBar = {
            if (search.active) {
                SettingsSearchTopBar(query = search.query, onQueryChange = search.onQueryChange, onClose = search.onClose)
            } else {
                AppTopBar(
                    title = { Text(stringResource(if (detailOnly) selected.titleRes else R.string.settings_title)) },
                    navigationIcon = {
                        if (detailOnly) {
                            IconButton(onClick = onCloseDetail) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back_desc))
                            }
                        }
                    },
                    actions = { SettingsSearchButton(onClick = search.onOpen) },
                )
            }
        },
    ) { padding ->
        when {
            search.active -> SettingsSearchResults(search.query, search.results, search.onHit, padding)
            layout == SettingsLayout.Wide ->
                WidePanes(selected, rows, summaries, connectionError, onCategoryClick, padding, detailListState, highlightedRowId, scrollRequest, onScrollHandled)
            // Nur im schmalen Layout schiebt sich das Detail ueber die Liste (wie eine Unterseite, derselbe 220-ms-Takt); die Kopfleiste tauscht hart.
            // Der Wechsel von Suche, breitem Layout oder Drehung beginnt jeweils mit einem frischen AnimatedContent und damit ohne Uebergang.
            else -> AnimatedContent(
                targetState = detailOnly,
                // fillMaxSize: der Behaelter behaelt seine Groesse (sonst animiert AnimatedContent ihn per Feder von der Listenhoehe zur Detailhoehe, eine zweite Uhr neben dem Schieben).
                modifier = Modifier.fillMaxSize().testTag(SETTINGS_BODY_TEST_TAG),
                transitionSpec = {
                    val direction = if (targetState) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End
                    val spec = tween<IntOffset>(PAGE_SLIDE_MS, easing = EaseOutCubic)
                    slideIntoContainer(direction, spec) togetherWith slideOutOfContainer(direction, spec)
                },
                label = "settingsDetail",
            ) { showDetail ->
                if (showDetail) {
                    SettingsDetailList(selected, rows.getValue(selected), connectionError, showHeader = false, padding, detailListState, highlightedRowId, scrollRequest, onScrollHandled)
                } else {
                    SettingsCategoryList(selected = null, summaries = summaries, onCategoryClick = onCategoryClick, padding = padding, showChevron = true,
                        modifier = Modifier.testTag(SETTINGS_CATEGORY_LIST_TEST_TAG),
                    )
                }
            }
        }
    }
}

@Composable
private fun WidePanes(
    selected: SettingsCategory,
    rows: Map<SettingsCategory, List<SettingsRow>>,
    summaries: Map<SettingsCategory, String>,
    connectionError: UiText?,
    onCategoryClick: (SettingsCategory) -> Unit,
    padding: PaddingValues,
    detailListState: LazyListState,
    highlightedRowId: String?,
    scrollRequest: SettingsScrollRequest?,
    onScrollHandled: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val listWidth = settingsListWidth(maxWidth)
        Row(Modifier.fillMaxSize()) {
            SettingsCategoryList(
                selected, summaries, onCategoryClick, padding, showChevron = false,
                modifier = Modifier.width(listWidth).fillMaxHeight().testTag(SETTINGS_CATEGORY_LIST_TEST_TAG),
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsDetailList(selected, rows.getValue(selected), connectionError, showHeader = true, padding, detailListState, highlightedRowId, scrollRequest, onScrollHandled)
        }
    }
}

/** Die sechs Kategoriezeilen mit je einer Haarlinie dazwischen; [selected] ist nur im breiten Layout gesetzt. */
@Composable
private fun SettingsCategoryList(
    selected: SettingsCategory?,
    summaries: Map<SettingsCategory, String>,
    onCategoryClick: (SettingsCategory) -> Unit,
    padding: PaddingValues,
    showChevron: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 16.dp),
    ) {
        for (category in SettingsCategory.entries) {
            SettingsCategoryRow(
                category = category,
                summary = summaries.getValue(category),
                selected = category == selected,
                onClick = { onCategoryClick(category) },
                showChevron = showChevron,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * Die Zeilen einer Kategorie in einer `LazyColumn` (Tag [SETTINGS_LIST_TEST_TAG]). Im breiten Layout steht die Kategorieüberschrift als erste
 * Zeile ([showHeader]); im Detail des schmalen Layouts sagt sie die Kopfleiste schon. Der Verbindungsfehler steht nur über der Kategorie Verbindung.
 * Die Zeile [highlightedRowId] ist markiert; ein [scrollRequest] scrollt zu seiner Zeile (fehlt sie, etwa eine bedingte, bleibt die Liste stehen) und wird danach gemeldet.
 */
@Composable
private fun SettingsDetailList(
    category: SettingsCategory,
    rows: List<SettingsRow>,
    connectionError: UiText?,
    showHeader: Boolean,
    padding: PaddingValues,
    listState: LazyListState,
    highlightedRowId: String?,
    scrollRequest: SettingsScrollRequest?,
    onScrollHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(scrollRequest) {
        if (scrollRequest != null) {
            settingsDetailItemIndex(category, rows, scrollRequest.rowId, hasConnectionError = connectionError != null, showHeader = showHeader)
                ?.let { listState.scrollToItem(it) }
            onScrollHandled()
        }
    }
    LazyColumn(
        state = listState,
        modifier = modifier.testTag(SETTINGS_LIST_TEST_TAG),
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 16.dp,
            start = 16.dp,
            end = 16.dp,
        ),
    ) {
        if (category == SettingsCategory.Connection && connectionError != null) {
            item(key = "connection.error") {
                Column {
                    Text(connectionError.asString(), color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        if (showHeader) settingsCategory(category, rows, highlightedRowId) else settingsRowItems(rows, highlightedRowId)
    }
}

/**
 * Ohne [initialCategory] wählt das breite Layout [SettingsCategory.Connection] und das schmale zeigt die Liste; mit ihr wählt das breite Layout sie
 * und das schmale öffnet ihr Detail (Tests und spätere Einsprünge). Nur der erste Wert zählt, danach gilt der gemerkte Zustand.
 */
@Composable
internal fun rememberSettingsHostState(initialCategory: SettingsCategory?): SettingsHostState =
    rememberSaveable(saver = SettingsHostState.Saver) {
        SettingsHostState(initialCategory ?: SettingsCategory.Connection, detailOpen = initialCategory != null)
    }

// Vorschauen des Hosts: nur die zustandslosen Teile (SettingsHostContent, SettingsCategoryRow) — der SettingsScreen selbst hängt an ViewModels.

private val previewSummaries = mapOf(
    SettingsCategory.Connection to "Verbunden: OBDII",
    SettingsCategory.Display to "Standard · Metrische Einheiten",
    SettingsCategory.Alarms to "3 von 3 an",
    SettingsCategory.Recording to "Alle Fahrten",
    SettingsCategory.Vehicle to "Reichweite 280 km",
    SettingsCategory.Info to "Version 1.54.1",
)

private fun previewRows(category: SettingsCategory): List<SettingsRow> = listOf(
    SettingsRow("${category.name.lowercase()}.switch") {
        SettingsSwitchRow("Eine Einstellung", "Was sie bewirkt", checked = true, onCheckedChange = {})
    },
    SettingsRow("${category.name.lowercase()}.switch_off") {
        SettingsSwitchRow("Noch eine Einstellung", "Aus im Standard", checked = false, onCheckedChange = {})
    },
    SettingsRow("${category.name.lowercase()}.link") {
        SettingsLinkRow("Unterseite", "Was dahinter steht", onClick = {})
    },
)

private val previewRowsByCategory = SettingsCategory.entries.associateWith(::previewRows)

@Composable
private fun SettingsHostPreviewContent(layout: SettingsLayout, detailOpen: Boolean, error: UiText? = null) {
    SettingsHostContent(
        layout = layout,
        selected = SettingsCategory.Connection,
        detailOpen = detailOpen,
        rows = previewRowsByCategory,
        summaries = previewSummaries,
        connectionError = error,
        onCategoryClick = {},
        onCloseDetail = {},
    )
}

@Preview(name = "Settings wide · light", showBackground = true, widthDp = 890, heightDp = 420)
@Composable
private fun PreviewSettingsWideLight() {
    PreviewTheme(dark = false) { SettingsHostPreviewContent(SettingsLayout.Wide, detailOpen = false) }
}

@Preview(name = "Settings wide · dark", showBackground = true, widthDp = 890, heightDp = 420)
@Composable
private fun PreviewSettingsWideDark() {
    PreviewTheme(dark = true) { SettingsHostPreviewContent(SettingsLayout.Wide, detailOpen = false) }
}

@Preview(name = "Settings compact list · light", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewSettingsCompactListLight() {
    PreviewTheme(dark = false) { SettingsHostPreviewContent(SettingsLayout.Compact, detailOpen = false) }
}

@Preview(name = "Settings compact list · dark", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewSettingsCompactListDark() {
    PreviewTheme(dark = true) { SettingsHostPreviewContent(SettingsLayout.Compact, detailOpen = false) }
}

@Preview(name = "Settings compact detail · light", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewSettingsCompactDetailLight() {
    PreviewTheme(dark = false) {
        SettingsHostPreviewContent(SettingsLayout.Compact, detailOpen = true, error = UiText.DynamicString("Verbindung fehlgeschlagen"))
    }
}

@Preview(name = "Settings compact detail · dark", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewSettingsCompactDetailDark() {
    PreviewTheme(dark = true) { SettingsHostPreviewContent(SettingsLayout.Compact, detailOpen = true) }
}
