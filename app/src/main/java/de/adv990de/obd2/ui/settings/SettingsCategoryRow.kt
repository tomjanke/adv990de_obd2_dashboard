package de.adv990de.obd2.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.ui.theme.PreviewTheme

/** Breite des Streifens am Anfang der gewählten Kategoriezeile. */
internal val CATEGORY_SELECTION_BAR_WIDTH = 4.dp

/**
 * Eine Zeile der Kategorieliste: Titel, darunter die Zustandszeile ([summary]). Die ganze Zeile ist die Fläche (mindestens [SettingsRowMinHeight]);
 * für TalkBack ist sie **ein** Knoten (Titel und Zustand zusammen, `selected` im Layout mit zwei Spalten).
 * Gewählt = `secondaryContainer` plus ein 4 dp breiter Streifen in `primary` am Anfang; das Chevron ([showChevron]) gibt es nur in der Liste des schmalen Layouts.
 * Die Zustandszeile bricht um (große Schrift), die Zeile wächst mit.
 */
@Composable
internal fun SettingsCategoryRow(
    category: SettingsCategory,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showChevron: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val barColor = colors.primary
    // Auf secondaryContainer tragen die beiden Textfarben den Kontrast der Schemata (ColorSchemesTest); onSurfaceVariant ist dort nicht geprüft.
    val titleColor = if (selected) colors.onSecondaryContainer else colors.onSurface
    val summaryColor = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(category.testTag)
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .drawBehind {
                if (selected) {
                    val width = CATEGORY_SELECTION_BAR_WIDTH.toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
                    drawRect(barColor, topLeft = Offset(x, 0f), size = Size(width, size.height))
                }
            }
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { this.selected = selected }
            .heightIn(min = SettingsRowMinHeight)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(category.titleRes), style = MaterialTheme.typography.titleMedium, color = titleColor)
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = summaryColor, overflow = TextOverflow.Clip)
        }
        if (showChevron) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun CategoryRowsPreviewContent() {
    Column {
        SettingsCategoryRow(SettingsCategory.Connection, "Verbunden: OBDII", selected = true, onClick = {})
        SettingsCategoryRow(SettingsCategory.Display, "Standard · Metrische Einheiten", selected = false, onClick = {})
        SettingsCategoryRow(SettingsCategory.Alarms, "3 von 3 an", selected = false, onClick = {}, showChevron = true)
    }
}

@Preview(name = "Settings category rows · light", showBackground = true, widthDp = 360)
@Composable
private fun PreviewSettingsCategoryRowsLight() {
    PreviewTheme(dark = false) { CategoryRowsPreviewContent() }
}

@Preview(name = "Settings category rows · dark", showBackground = true, widthDp = 360)
@Composable
private fun PreviewSettingsCategoryRowsDark() {
    PreviewTheme(dark = true) { CategoryRowsPreviewContent() }
}
