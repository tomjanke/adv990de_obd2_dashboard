package de.adv990de.obd2.crash

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Eine Zeile des App-Logs im Auszug unter einem Absturzbericht (ohne Room-Typ: das Paket `crash` kennt die Datenbank nicht). */
data class CrashLogLine(val timestamp: Long, val level: String, val message: String)

private val LINE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneOffset.UTC)
private const val EXCEPTION_MARK = "--- exception ---"
private const val LOG_MESSAGE_MAX_CHARS = 300

/**
 * Haengt den Auszug des App-Logs an den gespeicherten Bericht. Das geschieht erst beim Ansehen (im Absturzmoment ist die Datenbank nicht verlaesslich) und
 * ist Teil des angezeigten Textes: was der Nutzer teilt, ist genau das, was er sieht. Die Zeiten sind UTC wie im Kopf des Berichts.
 */
fun withAppLogTail(stored: String, tail: List<CrashLogLine>): String = buildString {
    append(stored)
    if (!stored.endsWith("\n")) append('\n')
    if (tail.isEmpty()) {
        append("--- app log (no lines before the crash) ---\n")
    } else {
        append("--- app log (last ").append(tail.size).append(" lines before the crash) ---\n")
        for (line in tail) {
            val message = line.message.replace(Regex("\r\n|\r|\n"), " ")
            append(LINE_TIME.format(Instant.ofEpochMilli(line.timestamp))).append(' ').append(line.level).append(' ')
            append(if (message.length > LOG_MESSAGE_MAX_CHARS) message.take(LOG_MESSAGE_MAX_CHARS) + "…" else message).append('\n')
        }
    }
}

/** Die erste Zeile der Ausnahme (`Klasse: Meldung`) — die Kopfzeile einer Zeile in der Liste. */
fun crashLogHeadline(text: String?): String {
    val after = text?.substringAfter("$EXCEPTION_MARK\n", missingDelimiterValue = "") ?: ""
    return after.lineSequence().firstOrNull()?.trim().orEmpty().ifEmpty { "(unreadable report)" }
}
