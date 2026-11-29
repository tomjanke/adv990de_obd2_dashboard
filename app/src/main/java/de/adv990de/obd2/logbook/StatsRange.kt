package de.adv990de.obd2.logbook

import java.time.LocalDate

/**
 * Der Zeitraum der Auswertung im Logbuch (Auftrag des Nutzers 2026-11-30): die letzten 6 Monate, 1 Jahr oder 2 Jahre; [ALL] = nichts gewaehlt, alle Werte. Der Zeitraum gilt fuer Tanken, Oel und
 * Kuehlfluessigkeit, auf den Karten, im Diagramm und in den Kennzahlen (auch im Durchschnitt), nicht fuer die Wartungs-Uebersicht und nicht fuer die Liste.
 */
enum class StatsRange {
    ALL,
    MONTHS_6,
    YEAR_1,
    YEARS_2,
    ;

    /** Das fruehste Datum, ab dem ein Intervall zaehlt (der Tag selbst zaehlt mit); `null` = alle. Gerechnet in Kalendermonaten bzw. -jahren ab [today], am Monatsende auf den letzten Tag des Zielmonats. */
    fun since(today: LocalDate): LocalDate? = when (this) {
        ALL -> null
        MONTHS_6 -> today.minusMonths(6)
        YEAR_1 -> today.minusYears(1)
        YEARS_2 -> today.minusYears(2)
    }

    companion object {
        /** Die Chips der Oberflaeche in ihrer Reihenfolge: es gibt keinen Chip fuer „alle“ — ein Tipp auf den gewaehlten Chip hebt die Wahl auf. */
        val CHOICES: List<StatsRange> = listOf(MONTHS_6, YEAR_1, YEARS_2)
    }
}

/** Was ein Tipp auf den Chip [tapped] tut, wenn [current] gewaehlt ist: der gewaehlte Chip hebt die Wahl auf (alle Werte), jeder andere waehlt seinen Zeitraum. */
fun toggleStatsRange(current: StatsRange, tapped: StatsRange): StatsRange = if (tapped == StatsRange.ALL || tapped == current) StatsRange.ALL else tapped
