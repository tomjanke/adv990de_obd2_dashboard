package de.adv990de.obd2.ui.theme

import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Phase 2 der Neugestaltung ("Cockpit-Pro"): alle fuenf Material-Formen sind eckig. Chips, der Knopf "Eintrag",
 * Karten, Menues, Snackbar, Sheet und Datumsdialog lesen ihre Form aus `MaterialTheme.shapes` und werden damit
 * ohne Eingriff an jeder Aufrufstelle eckig. Schalter, Symbolknoepfe und Badges haben in Material feste Rundungen
 * und bleiben rund (Entscheidung des Nutzers, Spec Punkt 8). Dokumentierte M3-Abweichung (CLAUDE.md).
 */
/**
 * Material3 1.5.0 verlangt fuer `Shapes` eine `CornerBasedShape` (`RectangleShape` ist keine): Ecken mit 0 dp sind
 * pixelgleich eckig und das, was `Shapes` annimmt (Ruling im Plan-Ledger, Task 1).
 */
val SquareCorners = RoundedCornerShape(0.dp)

val CockpitShapes: Shapes = Shapes(
    extraSmall = SquareCorners,
    small = SquareCorners,
    medium = SquareCorners,
    large = SquareCorners,
    extraLarge = SquareCorners,
)
