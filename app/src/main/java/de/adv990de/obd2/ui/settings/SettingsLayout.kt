package de.adv990de.obd2.ui.settings

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Wie die Einstellungsseite aufgebaut ist: [Wide] = Kategorieliste links, die Zeilen der gewählten Kategorie rechts;
 * [Compact] = entweder die Kategorieliste oder das Detail einer Kategorie. Entschieden wird nach der **Breite** des Fensters, nicht nach der Ausrichtung.
 */
internal enum class SettingsLayout { Wide, Compact }

/** Ab dieser Fensterbreite stehen zwei Spalten (wie `WIDE_BREAKPOINT` im Logbuch): das Pixel 8 Pro quer hat rund 890 dp, hochkant rund 448 dp. */
internal val SETTINGS_WIDE_BREAKPOINT = 600.dp

internal fun settingsLayoutFor(width: Dp): SettingsLayout =
    if (width >= SETTINGS_WIDE_BREAKPOINT) SettingsLayout.Wide else SettingsLayout.Compact

/** Breite der linken Spalte im Layout [SettingsLayout.Wide]: höchstens 320 dp und höchstens 40 % der Fensterbreite. */
internal fun settingsListWidth(maxWidth: Dp): Dp = minOf(320.dp, maxWidth * 0.4f)
