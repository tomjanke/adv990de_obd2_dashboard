package de.adv990de.obd2.report

import de.adv990de.obd2.obd.WHITESPACE
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Der Verbindungsbericht (Bereich "Info" im Reiter "Fahrzeug"): was Adapter und Steuergeraet auf eine feste, rein lesende Befehlsreihe
 * geantwortet haben, als Text, den der Nutzer liest, kopiert oder teilt. Dieses Modell und das Format sind rein (kein Android);
 * das Lesen steht in `data/ConnectionReportReads`.
 *
 * Der Bericht beschreibt, was gesehen wurde, und faellt kein Urteil ("kompatibel" gibt es nicht). Er enthaelt nie: den Wert der FIN,
 * die MAC-Adresse, Fehlercodes, einen Standort, Fahrt- oder Logbuchdaten.
 */

/** Wie eine Antwort ausfiel — eine feste Liste, damit Berichte vergleichbar sind. */
enum class ReportOutcome(val label: String) {
    OK("ok"),
    NO_DATA("no data"),
    EMPTY("empty"),
    TIMEOUT("timeout"),
    UNREADABLE("unreadable"),
    SKIPPED("skipped"),
}

/** Eine Zeile des Berichts: der Befehl, die auf eine Zeile gekuerzte Antwort (`null` bei Zeitlimit, Uebersprungenem oder bewusst Verborgenem) und die Ergebnisart. */
data class ReportLine(val command: String, val raw: String?, val outcome: ReportOutcome)

/**
 * Alles, was die Befehlsreihe ergeben hat. [supportedPids] ist die Menge der der App bekannten PIDs, die das Steuergeraet beim Verbinden meldete
 * (`null` = keine gefunden). Von der FIN steht nur, ob sie lesbar war — [vinHas17Chars] ist `null`, wenn sie es nicht war.
 */
data class LinkFacts(
    val adapterName: String?,
    val resetAnswer: String?,
    val resetMillis: Long?,
    val adapterLines: List<ReportLine>,
    val rangeLines: List<ReportLine>,
    val supportedPids: Set<String>?,
    val probeLines: List<ReportLine>,
    val mode03: ReportLine,
    val mode03CodeCount: Int?,
    val vin: ReportOutcome,
    val vinHas17Chars: Boolean?,
)

data class ReportHeader(val appVersion: String, val androidApi: Int, val phone: String, val createdAtUtc: Instant)

private val BANNER = Regex("""^(SEARCHING\.\.\.|BUS INIT:\s*(\.\.\.)?\s*OK)\s*""")

/**
 * Ordnet die Rohantwort auf einen Befehl einer Ergebnisart zu. [positiveEcho] ist der Anfang einer positiven Antwort ("41 0C"); `OK` ist die
 * Antwort nur, wenn sie ihn (als ganze Worte, nach einem Banner wie "SEARCHING...") traegt. Ein Adapter, der jeden Befehl nur mit "OK"
 * quittiert (der MWT_OBD2 tut es), ergibt damit `UNREADABLE` — der Rohtext steht trotzdem im Bericht. Ohne Echo (`null`, die AT-Befehle) ist jede
 * nicht leere Antwort `OK`: ein Adapterbefehl hat kein festes Antwortformat.
 */
fun classifyAnswer(raw: String, positiveEcho: String?): ReportOutcome {
    val text = raw.trim().uppercase(Locale.ROOT).replace(WHITESPACE, " ")
    if (text.isEmpty()) return ReportOutcome.EMPTY
    if (positiveEcho == null) return ReportOutcome.OK
    if ("NO DATA" in text) return ReportOutcome.NO_DATA
    var body = text
    while (true) {
        val banner = BANNER.find(body) ?: break
        body = body.substring(banner.value.length)
    }
    val echo = positiveEcho.uppercase(Locale.ROOT)
    return if (body == echo || body.startsWith("$echo ")) ReportOutcome.OK else ReportOutcome.UNREADABLE
}

private val TIME_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC)

/** Der Berichtstext (Englisch: Berichte gehen in ein englisches Issue-Formular), feste Abschnitte, eine Zeile je [ReportLine]: `<Befehl>: <Antwort oder -> [<Ergebnisart>]`. */
fun formatConnectionReport(header: ReportHeader, link: LinkFacts): String = buildString {
    fun line(text: String) = append("  ").append(text).append('\n')
    fun report(l: ReportLine) = line("${l.command}: ${l.raw ?: "-"} [${l.outcome.label}]")

    append("OBD Dashboard connection report\n\n")

    append("App\n")
    line("version: ${header.appVersion}")
    line("Android API: ${header.androidApi}")
    line("phone: ${header.phone}")
    line("created: ${TIME_FORMAT.format(header.createdAtUtc)}")

    append("\nAdapter\n")
    line("name: ${link.adapterName ?: "-"}")
    val reset = link.resetAnswer?.let { answer -> "$answer (${link.resetMillis ?: "?"} ms)" } ?: "-"
    line("ATZ (at connect): $reset")
    link.adapterLines.forEach(::report)

    append("\nECU mode 01\n")
    link.rangeLines.forEach(::report)
    line("supported PIDs: ${link.supportedPids?.takeIf { it.isNotEmpty() }?.sorted()?.joinToString(", ") ?: "none found"}")
    link.probeLines.forEach(::report)

    append("\nECU mode 03\n")
    report(link.mode03)
    link.mode03CodeCount?.let { line("stored codes: $it (not listed)") }

    append("\nECU mode 09\n")
    line(
        when {
            link.vin == ReportOutcome.OK && link.vinHas17Chars == true -> "vin: readable, 17 chars"
            link.vin == ReportOutcome.OK -> "vin: readable, other length"
            else -> "vin: not available [${link.vin.label}]"
        },
    )
}
