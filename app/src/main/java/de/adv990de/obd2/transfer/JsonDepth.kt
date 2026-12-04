package de.adv990de.obd2.transfer

/** Hoechste erlaubte Klammertiefe in `settings.json` und `counters.json` (die Dateien haben zwei Ebenen). */
internal const val MAX_JSON_DEPTH = 16

/**
 * `false`, sobald die Verschachtelung von `{` und `[` ausserhalb von Zeichenketten [max] uebersteigt. `org.json` parst rekursiv ohne Grenze und wirft bei
 * tiefer Verschachtelung einen `StackOverflowError` (ein `Error`, den kein `catch (e: Exception)` faengt): ein Paket mit 100 000 `[` passt in die Groessengrenze
 * des Eintrags und beendete sonst die App. Zaehlt in einem Durchgang ohne Rekursion; bricht beim Ueberschreiten sofort ab.
 *
 * **Der Zaehler muss dort ein `"` als Zeichenkettenanfang sehen, wo der Parser es auch tut.** Androids `JSONTokener` ist nachsichtig (Kommentare `//`, `#`, `/* */`, `'einfach'`
 * gequotete Zeichenketten, unquotierte Literale, `=`/`;` als Trenner), und ein unquotiertes Literal endet erst an `{}[]/\:,=;#`, Leerzeichen, Tab oder `\f` — **nicht** an `"`, nicht an
 * `\n` oder `\r`: in `[x",[[[` liest der Parser `x"` als Literal und rekursiert danach in die `[`, waehrend ein Zaehler, der das `"` fuer einen Anfang haelt, sie nicht zaehlt.
 * Deshalb gilt ausserhalb von Zeichenketten eine **strenge Whitelist** (fail-closed), statt die Nachsicht des Parsers nachzubauen: nur `{ } [ ] , :`, Leerzeichen, Tab, `\n`, `\r`,
 * `"` und die Zeichen von Zahlen und `true`/`false`/`null` (`A-Z a-z 0-9 + - .`); alles andere ist `false`. Ein Literal darf nicht von `"` gefolgt sein, auch nicht ueber `\n`/`\r` hinweg
 * (dort laeuft es im Parser weiter); `\n` und `\r` lassen ein offenes Literal offen. Gueltiges JSON besteht diese Pruefung immer.
 */
internal fun jsonDepthWithin(text: String, max: Int = MAX_JSON_DEPTH): Boolean {
    var depth = 0
    var inString = false
    var escaped = false
    var afterToken = false
    for (c in text) {
        if (inString) {
            when {
                escaped -> escaped = false
                c == '\\' -> escaped = true
                c == '"' -> inString = false
            }
            continue
        }
        val token = c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '+' || c == '-' || c == '.'
        when {
            c == '"' -> {
                if (afterToken) return false
                inString = true
            }
            // \n und \r beenden ein Literal im Parser nicht: ein offenes Literal bleibt offen (ein `"` danach waere Teil davon), sonst aendert sich nichts.
            c == '\n' || c == '\r' -> continue
            c == '{' || c == '[' -> if (++depth > max) return false
            c == '}' || c == ']' -> if (depth > 0) depth--
            c == ',' || c == ':' || c == ' ' || c == '\t' || token -> Unit
            else -> return false
        }
        afterToken = token
    }
    return true
}
