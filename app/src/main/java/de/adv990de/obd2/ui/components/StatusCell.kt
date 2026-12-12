package de.adv990de.obd2.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.ui.theme.PreviewTheme
import de.adv990de.obd2.ui.theme.StatusColors

/**
 * Die Statussymbole im Kopf des Dashboards (Track und Bluetooth, Phase 5): je eine **56 × 56 dp** grosse Zelle (die 56-dp-Regel gilt fuer die Zelle, nicht fuer das Symbol), darin ein
 * **32-dp-Symbol** und — als Zustand neben der Farbe — eine **Marke oben rechts am Symbol**. Masse aus `glyph()`/`badge()` des Mockups (`2026-12-12-dashboard-phase5-mockups`): die Marke
 * hat den Durchmesser 0,34 × 32 dp (11 dp), ihr Mittelpunkt liegt 0,40 × 32 dp (12,8 dp) rechts und oberhalb der Symbolmitte, ein 2 dp breiter Ring in der Hintergrundfarbe trennt sie vom Symbol.
 */
internal val STATUS_CELL_SIZE = 56.dp
internal val STATUS_GLYPH_SIZE = 32.dp
internal val STATUS_BADGE_OFFSET = 12.8.dp
internal val STATUS_BADGE_DOT = 11.dp
private val STATUS_BADGE_RING = 2.dp

/** Der Kasten des Symbols ([STATUS_GLYPH_SIZE]); Symbol und [StatusBadge] stehen darin, die Marke ragt ueber den Rand des Kastens hinaus (die Zelle ist gross genug). */
@Composable
internal fun StatusGlyphBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.size(STATUS_GLYPH_SIZE), contentAlignment = Alignment.Center, content = content)
}

/** Die Marke oben rechts am Symbol: [content] fuellt den Kreis von [STATUS_BADGE_DOT], der Ring um ihn hat die Hintergrundfarbe der App. */
@Composable
internal fun BoxScope.StatusBadge(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .absoluteOffset(x = STATUS_BADGE_OFFSET, y = -STATUS_BADGE_OFFSET) // absolut: die Symbole spiegeln sich unter RTL nicht, die Marke bleibt oben rechts
            .size(STATUS_BADGE_DOT + STATUS_BADGE_RING * 2)
            .background(MaterialTheme.colorScheme.background, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(STATUS_BADGE_DOT), contentAlignment = Alignment.Center) { content() }
    }
}

/** Ein voller Punkt in [color] — die Marke „Aufnahme laeuft“ (rot). */
@Composable
internal fun StatusBadgeDot(color: Color) {
    Box(Modifier.fillMaxSize().background(color, CircleShape))
}

/** Die Marke „Nachfahren“: ein gruener Punkt mit einem kleinen dunklen Play-Dreieck (optisch mittig, der Schwerpunkt liegt etwas links von der Mitte der Huelle). */
@Composable
internal fun StatusBadgePlay() {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(StatusColors.TrafficLightGreen)
        val h = 2.5.dp.toPx()
        val w = 4.dp.toPx()
        val left = center.x - w * 0.4f
        drawPath(
            Path().apply {
                moveTo(left, center.y - h)
                lineTo(left + w, center.y)
                lineTo(left, center.y + h)
                close()
            },
            StatusColors.OnTrafficLightGreen,
        )
    }
}

// region — Previews

@Composable
private fun StatusCellPreviewContent() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
        StatusGlyphBox { Icon(RouteIcon, contentDescription = null, modifier = Modifier.fillMaxSize(), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        StatusGlyphBox {
            Icon(RouteIcon, contentDescription = null, modifier = Modifier.fillMaxSize(), tint = StatusColors.Critical)
            StatusBadge { StatusBadgeDot(StatusColors.Critical) }
        }
        StatusGlyphBox {
            Icon(RouteIcon, contentDescription = null, modifier = Modifier.fillMaxSize(), tint = StatusColors.TrafficLightGreen)
            StatusBadge { StatusBadgePlay() }
        }
    }
}

@Preview(name = "StatusCell (light)", showBackground = true)
@Composable
private fun PreviewStatusCellLight() {
    PreviewTheme(dark = false) { StatusCellPreviewContent() }
}

@Preview(name = "StatusCell (dark)", showBackground = true)
@Composable
private fun PreviewStatusCellDark() {
    PreviewTheme(dark = true) { StatusCellPreviewContent() }
}

// endregion
