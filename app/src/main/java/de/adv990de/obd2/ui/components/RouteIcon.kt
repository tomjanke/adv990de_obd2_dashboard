package de.adv990de.obd2.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Die Doppelkurve fuer „Fahrten“ und fuer das Track-Symbol im Kopf des Dashboards (Phase 5 der Neugestaltung): zwei Kreise (Start und Ziel) und eine S-foermige Strecke dazwischen.
 *
 * Eine **eigene Strichzeichnung** (Viewport 24 × 24, Strichbreite 2, runde Enden und Ecken) aus der Geometrie des Mockups (`ROUTE` in `2026-12-12-dashboard-phase5-mockups/index.html`),
 * keine Kopie aus einer Symbolbibliothek — deshalb steht sie nicht in [AppIcons] (dort halten Tests „ein schwarzer Fuellpfad, kopiert aus Material“) und braucht keinen Lizenzeintrag.
 * Die Strichfarbe ist Schwarz und wird beim Zeichnen mit `tint` ersetzt.
 */
val RouteIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "RouteIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val stroke = SolidColor(Color.Black)
        // Kreis um (6, 19), Radius 2: zwei Halbbogen.
        path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(8f, 19f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = false, dx1 = -4f, dy1 = 0f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = false, dx1 = 4f, dy1 = 0f)
        }
        // Kreis um (18, 5), Radius 2.
        path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(20f, 5f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = false, dx1 = -4f, dy1 = 0f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = false, dx1 = 4f, dy1 = 0f)
        }
        // Die Strecke: von unten Mitte nach rechts, Bogen nach oben, zurueck nach links, Bogen nach oben, zur Mitte.
        path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 19f)
            horizontalLineToRelative(4.5f)
            arcToRelative(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, dx1 = 0f, dy1 = -7f)
            horizontalLineToRelative(-8f)
            arcToRelative(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = 0f, dy1 = -7f)
            horizontalLineTo(12f)
        }
    }.build()
}
