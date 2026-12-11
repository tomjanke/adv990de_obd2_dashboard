package de.adv990de.obd2.ui.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.UiText
import de.adv990de.obd2.ui.theme.PreviewTheme

/**
 * Die Einstellungsseite als Host: hält den Zustand ([SettingsHostState]), entscheidet das Layout nach der Fensterbreite und fängt „Zurück“ ab,
 * solange im schmalen Layout ein Detail offen ist. Die Zeilen, die Zustandszeilen und der Verbindungsfehler kommen fertig herein (der
 * [SettingsScreen] baut sie aus seinen ViewModels); [layoutOverride] ist nur für Tests (Produktion: `null`).
 */
@Composable
internal fun SettingsHost(
    rows: Map<SettingsCategory, List<SettingsRow>>,
    summaries: Map<SettingsCategory, String>,
    connectionError: UiText?,
    initialCategory: SettingsCategory?,
    layoutOverride: SettingsLayout?,
    modifier: Modifier = Modifier,
) {
    val state = rememberSettingsHostState(initialCategory)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val layout = layoutOverride ?: settingsLayoutFor(maxWidth)
        // Zuerst schliesst "Zurueck" das Detail, erst dann verlaesst es die Seite.
        BackHandler(enabled = layout == SettingsLayout.Compact && state.detailOpen) { state.closeDetail() }
        SettingsHostContent(
            layout = layout,
            selected = state.selected,
            detailOpen = state.detailOpen,
            rows = rows,
            summaries = summaries,
            connectionError = connectionError,
            onCategoryClick = { state.choose(it, layout) },
            onCloseDetail = state::closeDetail,
        )
    }
}

/**
 * Der zustandslose Rahmen (für Vorschauen und Tests): Kopfleiste und je nach [layout] zwei Spalten oder Liste bzw. Detail.
 * Der Verbindungsfehler steht nur über den Zeilen der Kategorie Verbindung.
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
) {
    val detailOnly = layout == SettingsLayout.Compact && detailOpen
    // Eine Liste je Kategorie: ihr Zustand (Scrollposition) gehört zur gewählten Kategorie und bleibt über Drehung und Layoutwechsel erhalten.
    val detailListState = key(selected) { rememberLazyListState() }
    Scaffold(
        modifier = modifier.testTag(SETTINGS_HOST_TEST_TAG),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (detailOnly) selected.titleRes else R.string.settings_title)) },
                navigationIcon = {
                    if (detailOnly) {
                        IconButton(onClick = onCloseDetail) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back_desc))
                        }
                    }
                },
            )
        },
    ) { padding ->
        when {
            layout == SettingsLayout.Wide -> WidePanes(selected, rows, summaries, connectionError, onCategoryClick, padding, detailListState)
            detailOnly -> SettingsDetailList(selected, rows.getValue(selected), connectionError, showHeader = false, padding, detailListState)
            else -> SettingsCategoryList(selected = null, summaries = summaries, onCategoryClick = onCategoryClick, padding = padding, showChevron = true,
                modifier = Modifier.testTag(SETTINGS_CATEGORY_LIST_TEST_TAG),
            )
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
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val listWidth = settingsListWidth(maxWidth)
        Row(Modifier.fillMaxSize()) {
            SettingsCategoryList(
                selected, summaries, onCategoryClick, padding, showChevron = false,
                modifier = Modifier.width(listWidth).fillMaxHeight().testTag(SETTINGS_CATEGORY_LIST_TEST_TAG),
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsDetailList(selected, rows.getValue(selected), connectionError, showHeader = true, padding, detailListState)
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
 */
@Composable
private fun SettingsDetailList(
    category: SettingsCategory,
    rows: List<SettingsRow>,
    connectionError: UiText?,
    showHeader: Boolean,
    padding: PaddingValues,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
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
        if (showHeader) settingsCategory(category, rows) else items(rows, key = { it.id }) { it.content() }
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
