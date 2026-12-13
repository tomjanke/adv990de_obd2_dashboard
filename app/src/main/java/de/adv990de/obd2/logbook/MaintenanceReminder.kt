package de.adv990de.obd2.logbook

/**
 * Die zuletzt **gemeldete** Stufe einer Wartungsart (Marke der Erinnerung, persistiert): so meldet die taegliche Pruefung eine Art hoechstens einmal je Stufenwechsel und nicht jeden Tag
 * erneut. Es gibt nur [DueState.Soon] und [DueState.Overdue]; eine Art in Ordnung hat keine Marke.
 */
data class ReminderMark(val type: LogType, val state: DueState)

/** Die Stufe, ab der eine Erinnerung ueberhaupt in Frage kommt: [DueState.Ok] meldet nie. */
private fun DueState.isDue(): Boolean = this != DueState.Ok

/**
 * Welche Wartungsarten die Erinnerung heute meldet (Reihenfolge der [rows]): die, deren Gesamtstufe ([overallState], die schlechtere von Kilometern und Zeit — eine Art, bei der beide
 * Regeln anschlagen, gibt **eine** Meldung) [DueState.Soon] oder [DueState.Overdue] ist **und** hoeher als die gemerkte Stufe in [marks] (keine Marke = [DueState.Ok]). Eine Art ohne Regel
 * ([overallState] `null`) meldet nie. Rein, JVM-getestet; die Zeitfaelligkeit zaehlt auch ohne Kilometerschaetzung (das Motorrad darf stehen).
 */
fun remindersToSend(rows: List<MaintenanceRow>, marks: Map<LogType, DueState>): List<MaintenanceRow> =
    rows.filter { row ->
        val state = overallState(row)
        state != null && state.isDue() && state > (marks[row.item.type] ?: DueState.Ok)
    }

/**
 * Die Marken nach einem Lauf: je Art in [rows] die **aktuelle** Gesamtstufe, wenn sie faellig ist ([DueState.Soon]/[DueState.Overdue]), sonst keine Marke — sinkt die Stufe (ein neuer Eintrag
 * im Logbuch bringt sie auf [DueState.Ok], ein Intervall wird geloescht oder verlaengert), faellt die Marke mit, und eine spaetere Faelligkeit meldet wieder. Marken von Arten ohne Zeile in
 * [rows] bleiben unveraendert. Gilt fuer **jeden** Lauf, auch fuer die Arten, die nicht gemeldet wurden (gleiche Stufe wie die Marke: bleibt). Rein, JVM-getestet.
 */
fun nextMarks(rows: List<MaintenanceRow>, marks: Map<LogType, DueState>): Map<LogType, DueState> {
    val next = marks.toMutableMap()
    for (row in rows) {
        val state = overallState(row)
        if (state != null && state.isDue()) next[row.item.type] = state else next.remove(row.item.type)
    }
    return next
}
