package de.adv990de.obd2.ui.tracks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.adv990de.obd2.R
import de.adv990de.obd2.map.StreetName
import de.adv990de.obd2.ui.theme.PreviewTheme

const val STREET_LINE_TEST_TAG = "street_line"
const val STREET_REF_TEST_TAG = "street_ref"
const val STREET_NAME_TEST_TAG = "street_name"

/** So hoch ist die Zeile mindestens: sie springt nicht, wenn der Name kommt oder geht (Entwurf 2026-12-01). */
val STREET_LINE_MIN_HEIGHT = 40.dp

/**
 * Die aktuelle Strasse beim Nachfahren: links die Nummer (`ref`, „B 8“) als Schild mit Rahmen in `primary`, daneben der Name in einer Zeile. Er schrumpft bis 12 sp, statt abgeschnitten zu
 * werden, und kuerzt erst dann mit „…“. Ohne Strasse steht „–“ in gedaempfter Farbe (der Platz bleibt, nichts springt). Beim Wechsel blendet der Text in 180 ms ueber, ohne Federn.
 * Keine Schaltflaeche, keine Beruehrung; eine Beschreibung fuer TalkBack nennt die Strasse — ausser mit [announce] = false (im HUD: sein Text wuerde bei jedem Strassenwechsel neu angesagt).
 */
@Composable
fun StreetNameLine(street: StreetName?, modifier: Modifier = Modifier, compact: Boolean = false, announce: Boolean = true) {
    val description = if (street != null && !street.isEmpty) stringResource(R.string.street_line_desc, street.text) else stringResource(R.string.street_line_unknown)
    val style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge
    Row(
        modifier.fillMaxWidth().heightIn(min = STREET_LINE_MIN_HEIGHT).testTag(STREET_LINE_TEST_TAG)
            .then(if (announce) Modifier.semantics(mergeDescendants = true) { contentDescription = description } else Modifier.clearAndSetSemantics { }),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = street?.takeIf { !it.isEmpty },
            transitionSpec = { fadeIn(tween(180, easing = EaseOutCubic)) togetherWith fadeOut(tween(180, easing = EaseOutCubic)) },
            label = "streetName",
        ) { shown ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val ref = shown?.ref?.takeIf { it.isNotBlank() }
                val name = shown?.name?.takeIf { it.isNotBlank() }
                if (ref != null) {
                    Box(Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary).padding(horizontal = 6.dp, vertical = 1.dp).testTag(STREET_REF_TEST_TAG)) {
                        Text(ref, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
                    }
                }
                when {
                    name != null -> Text(
                        name,
                        style = style,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize),
                        modifier = Modifier.testTag(STREET_NAME_TEST_TAG),
                    )
                    ref == null -> Text("–", style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag(STREET_NAME_TEST_TAG))
                }
            }
        }
    }
}

@Preview(widthDp = 320)
@Composable
private fun PreviewStreetNameLineLight() = PreviewTheme(dark = false) { StreetNameLine(StreetName("Hanauer Landstraße", "B 8"), Modifier.padding(8.dp)) }

@Preview(widthDp = 320)
@Composable
private fun PreviewStreetNameLineDark() = PreviewTheme(dark = true) { StreetNameLine(StreetName("Hanauer Landstraße", "B 8"), Modifier.padding(8.dp)) }

@Preview(widthDp = 200)
@Composable
private fun PreviewStreetNameLineLongDark() = PreviewTheme(dark = true) { StreetNameLine(StreetName("Bürgermeister-Ludwig-Hartmann-Allee", "L 3001"), Modifier.padding(8.dp)) }

@Preview(widthDp = 320)
@Composable
private fun PreviewStreetNameLineUnknownLight() = PreviewTheme(dark = false) { StreetNameLine(null, Modifier.padding(8.dp)) }
