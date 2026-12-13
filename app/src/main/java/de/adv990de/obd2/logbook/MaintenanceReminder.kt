package de.adv990de.obd2.logbook

/** Die Stufe, ab der eine Erinnerung ueberhaupt in Frage kommt: [DueState.Ok] meldet nie. */
private fun DueState.isDue(): Boolean = this != DueState.Ok

/**
 * Welche Wartungsarten die Erinnerung heute meldet (Reihenfolge der [rows]): die, deren Gesamtstufe ([overallState], die schlechtere von Kilometern und Zeit — eine Art, bei der beide
 * Regeln anschlagen, gibt **eine** Meldung) [DueState.Soon] oder [DueState.Overdue] ist **und** hoeher als die gemerkte Stufe in [marks] (keine Marke = [DueState.Ok]). Eine Art ohne Regel
 * ([overallState] `null`) meldet nie. (Dass die Stufe faellig ist, folgt aus dem Vergleich: ueber der gemerkten Stufe, mindestens [DueState.Ok], ist sie [DueState.Soon] oder mehr.) Rein, JVM-getestet; die Zeitfaelligkeit zaehlt auch ohne Kilometerschaetzung (das Motorrad darf stehen).
 */
fun remindersToSend(rows: List<MaintenanceRow>, marks: Map<LogType, DueState>): List<MaintenanceRow> =
    rows.filter { row ->
        val state = overallState(row)
        state != null && state > (marks[row.item.type] ?: DueState.Ok)
    }

/**
 * Die Marken nach einem Lauf: je Art in [rows] die **aktuelle** Gesamtstufe, wenn sie faellig ist ([DueState.Soon]/[DueState.Overdue]), sonst keine Marke — sinkt die Stufe (ein neuer Eintrag
 * im Logbuch bringt sie auf [DueState.Ok], ein Intervall wird geloescht oder verlaengert), faellt die Marke mit, und eine spaetere Faelligkeit meldet wieder. Marken von Arten ohne Zeile in
 * [rows] bleiben unveraendert. Gilt fuer **jeden** Lauf, auch fuer die Arten, die nicht gemeldet wurden (gleiche Stufe wie die Marke: bleibt).
 *
 * Die Marken ruecken **unabhaengig davon** vor, ob eine Meldung wirklich angekommen ist — ausser fuer die Arten in [skip]: deren Marke bleibt, wie sie war (auch: keine), damit der naechste Lauf
 * sie erneut meldet. Der Aufrufer nennt dort die Arten, deren Meldung nicht gepostet werden konnte (Benachrichtigungen gesperrt, Berechtigung fehlt, Posten gescheitert); ohne das wuerde der
 * Nutzer nie mehr erinnert. Rein, JVM-getestet.
 */
fun nextMarks(rows: List<MaintenanceRow>, marks: Map<LogType, DueState>, skip: Set<LogType> = emptySet()): Map<LogType, DueState> {
    val next = marks.toMutableMap()
    for (row in rows) {
        if (row.item.type in skip) continue
        val state = overallState(row)
        if (state != null && state.isDue()) next[row.item.type] = state else next.remove(row.item.type)
    }
    return next
}

/** Die Stufe im Text der Marken (persistiert, nie aendern); `null` fuer [DueState.Ok], das keine Marke ist. */
private fun DueState.markName(): String? = when (this) {
    DueState.Soon -> "SOON"
    DueState.Overdue -> "OVERDUE"
    DueState.Ok -> null
}

/** Das Trennzeichen zwischen Art und Stufe in einer Marke: `CHAIN_SMALL:SOON`. */
private const val MARK_SEPARATOR = ':'

/**
 * Die Marken als Text fuer den DataStore: `ART:STUFE` je Marke, durch Komma getrennt (`CHAIN_SMALL:SOON,TIRE_CHANGE:OVERDUE`), Arten als [LogType.name], Stufen als `SOON`/`OVERDUE`.
 * **Persistierter Zustand — das Format nie aendern.** Geschrieben werden nur Wartungsarten ([MAINTENANCE_TYPES]) mit einer faelligen Stufe; alles andere kann nie eine Marke sein und bleibt weg.
 * Die Reihenfolge ist die der Arten. Leere Marken ergeben den leeren Text.
 */
fun encodeReminderMarks(marks: Map<LogType, DueState>): String =
    MAINTENANCE_TYPES.mapNotNull { type -> marks[type]?.markName()?.let { "${type.name}$MARK_SEPARATOR$it" } }.joinToString(",")

/**
 * Liest die Marken aus dem Text von [encodeReminderMarks]: ein fehlerhafter, unbekannter oder nicht faelliger Eintrag (falsche Form, unbekannte Art, eine Art ausserhalb der Wartung, Stufe `OK` oder
 * unbekannt) wird **uebergangen**, die uebrigen bleiben — ein von Hand beschaedigter Wert darf nie die Erinnerung beenden. `null` und leer ergeben keine Marken. Leerzeichen um einen Eintrag zaehlen nicht.
 */
fun decodeReminderMarks(text: String?): Map<LogType, DueState> {
    if (text.isNullOrBlank()) return emptyMap()
    val result = mutableMapOf<LogType, DueState>()
    for (entry in text.split(',')) {
        val parts = entry.trim().split(MARK_SEPARATOR)
        if (parts.size != 2) continue
        val type = MAINTENANCE_TYPES.firstOrNull { it.name == parts[0] } ?: continue
        val state = listOf(DueState.Soon, DueState.Overdue).firstOrNull { it.markName() == parts[1] } ?: continue
        result[type] = state
    }
    return result
}
