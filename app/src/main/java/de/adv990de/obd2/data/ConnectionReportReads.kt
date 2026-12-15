package de.adv990de.obd2.data

import de.adv990de.obd2.obd.DtcParser
import de.adv990de.obd2.obd.ElmController
import de.adv990de.obd2.obd.InitResult
import de.adv990de.obd2.obd.VinDecoder
import de.adv990de.obd2.obd.compactForLog
import de.adv990de.obd2.obd.model.ObdException
import de.adv990de.obd2.report.LinkFacts
import de.adv990de.obd2.report.ReportLine
import de.adv990de.obd2.report.ReportOutcome
import de.adv990de.obd2.report.classifyAnswer
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.util.Locale

/** Hoechstlaenge einer Antwort im Bericht (eine Zeile). */
private const val MAX_REPORT_ANSWER_CHARS = 120

/**
 * Das Lesen der Fakten fuer den Verbindungsbericht: eine **feste, rein lesende** Befehlsreihe ueber eine bestehende Verbindung — drei
 * Adapter-Lesebefehle (`ATI`, `ATDPN`, `ATRV`), die Bereichsabfragen `0100`/`0120`/`0140`, zwei Probewerte (`010C`, `0105`), Modus 03 und `0902`.
 * Nie Modus 04, nie `ATZ` oder ein Einstellungsbefehl.
 *
 * **Fuenfte Form der Zeitlimit-Richtlinie (s. KDoc an [ObdRepository]): ueberspringen, nie trennen.** Ein Zeitlimit eines Befehls ist eine Zeile
 * des Berichts (`timeout`), die Reihe laeuft weiter, die Verbindung bleibt; die Befehle gehen einzeln durch den Mutex des Controllers, die Live-Anzeige
 * laeuft weiter. Nur eine verlorene Verbindung ([ObdException.ConnectionLost]) trennt wie ueberall ([onLinkBroken], controllerbezogen, PRO-11) und
 * wird weitergereicht: es gibt keinen Teilbericht.
 *
 * Was nie im Ergebnis steht: der Wert der FIN (nur "lesbar", "17 Zeichen"), die Fehlercodes (nur ihre Zahl), die rohe Antwort auf Modus 03 und `0902`.
 */
internal class ConnectionReportReads(
    private val dtcParser: DtcParser,
    private val onLinkBroken: suspend (ElmController) -> Unit,
) {

    /** Die Antwort auf einen Befehl samt Ergebnisart; [raw] ist `null` bei Zeitlimit und wenn der Adapter keinen Text lieferte. */
    private class Answer(val raw: String?, val outcome: ReportOutcome)

    suspend fun collect(
        controller: ElmController,
        adapterName: String?,
        init: InitResult?,
        supported: Set<String>?,
    ): LinkFacts {
        val adapterLines = listOf("ATI", "ATDPN", "ATRV").map { line(it, ask(controller, it, echo = null)) }
        val rangeLines = listOf("0100" to "41 00", "0120" to "41 20", "0140" to "41 40").map { (cmd, echo) -> line(cmd, ask(controller, cmd, echo)) }
        val probeLines = listOf("010C" to "41 0C", "0105" to "41 05").map { (cmd, echo) -> line(cmd, ask(controller, cmd, echo)) }

        // Modus 03: Ergebnisart und Zahl der Codes. Die Antwort traegt die Codes selbst und steht deshalb nur im Bericht, wenn sie KEINE positive Antwort ist.
        val answer03 = ask(controller, "03", echo = "43")
        var outcome03 = answer03.outcome
        var codeCount: Int? = null
        if (outcome03 == ReportOutcome.OK) {
            try {
                codeCount = dtcParser.parse(answer03.raw.orEmpty(), isPending = false).size
            } catch (_: ObdException) {
                outcome03 = ReportOutcome.UNREADABLE
            }
        }
        val mode03 = ReportLine("03", answer03.raw?.compact()?.takeIf { outcome03 != ReportOutcome.OK }, outcome03)

        // 0902: nur die Ergebnisart und ob 17 Zeichen herauskamen; der Text der FIN wird sofort verworfen, die Rohantwort nie aufgehoben.
        val answerVin = ask(controller, "0902", echo = null)
        var vinOutcome = answerVin.outcome
        var vinHas17: Boolean? = null
        if (vinOutcome == ReportOutcome.OK) {
            val raw = answerVin.raw.orEmpty()
            val decoded = VinDecoder.decode(raw)
            vinOutcome = when {
                decoded != null -> ReportOutcome.OK.also { vinHas17 = decoded.length == VIN_LENGTH }
                "NO DATA" in raw.uppercase(Locale.ROOT) -> ReportOutcome.NO_DATA
                else -> ReportOutcome.UNREADABLE
            }
        }

        return LinkFacts(
            adapterName = adapterName,
            resetAnswer = init?.resetAnswer?.compact(),
            resetMillis = init?.resetMillis,
            adapterLines = adapterLines,
            rangeLines = rangeLines,
            supportedPids = supported,
            probeLines = probeLines,
            mode03 = mode03,
            mode03CodeCount = codeCount,
            vin = vinOutcome,
            vinHas17Chars = vinHas17,
        )
    }

    private fun line(command: String, answer: Answer) = ReportLine(command, answer.raw?.compact(), answer.outcome)

    private fun String.compact() = compactForLog(MAX_REPORT_ANSWER_CHARS)

    /**
     * Ein Befehl, nie ein Abbruch ausser durch eine verlorene Verbindung. Der [ElmController] liefert NO DATA und Banner als Text (er wirft sie nicht);
     * die Ausnahmen unten fangen, was ein Controller sonst noch melden kann, damit eine fehlende Antwort den Bericht nie abbricht.
     */
    private suspend fun ask(controller: ElmController, command: String, echo: String?): Answer =
        try {
            val raw = controller.sendCommand(command)
            Answer(raw, classifyAnswer(raw, echo))
        } catch (_: ObdException.Timeout) {
            Answer(null, ReportOutcome.TIMEOUT)
        } catch (e: ObdException.ConnectionLost) {
            // Wie in DiagnosticReads: ein verlorener Link wird nie als "verbunden" stehen gelassen, und das Trennen laeuft auch, wenn der Aufrufer gerade abbricht.
            withContext(NonCancellable) { onLinkBroken(controller) }
            throw e
        } catch (_: ObdException.NoData) {
            Answer(null, ReportOutcome.NO_DATA)
        } catch (_: ObdException) {
            Answer(null, ReportOutcome.UNREADABLE)
        }

    private companion object {
        const val VIN_LENGTH = 17
    }
}
