package de.adv990de.obd2.crash

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Collections
import java.util.IdentityHashMap

/** Die Angaben im Kopf eines Absturzberichts: nur Version, Android-Stufe, Telefonmodell, Zeit, Alter des Prozesses und Thread — nie eine Kennung. */
data class CrashLogHeader(
    val appVersion: String,
    val androidApi: Int,
    val phone: String,
    val atMillis: Long,
    val processAgeSeconds: Long,
    val threadName: String,
)

internal const val CRASH_MESSAGE_MAX_CHARS = 300
internal const val CRASH_FRAMES_PER_LINK = 40
internal const val CRASH_MAX_LINKS = 6

/** Hoechste Groesse eines Berichts in Bytes (UTF-8); der Speicher schneidet nochmals mit derselben Grenze. */
internal const val CRASH_LOG_MAX_BYTES = 32 * 1024

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC)
private val LINE_BREAKS = Regex("\r\n|\r|\n")
private const val TRUNCATED = "\n… truncated\n"

/**
 * Der Text eines Absturzberichts (englisch, wie der Verbindungsbericht): Kopf, dann die Kette der Ausnahmen mit ihren Frames.
 * Es stehen nur Klassen, Methoden, Dateinamen, Zeilen und die (gekuerzten, einzeiligen) Meldungen darin — keine Werte, keine Argumente.
 * Grenzen: Meldung 300 Zeichen, 40 Frames je Glied, 6 Glieder, 32 KB insgesamt; was fehlt, steht als Hinweis da.
 */
fun formatCrashLog(header: CrashLogHeader, error: Throwable): String {
    val text = buildString {
        append("OBD Dashboard crash report\n")
        append("app: ").append(header.appVersion).append('\n')
        append("android: ").append(header.androidApi).append('\n')
        append("phone: ").append(oneLine(header.phone)).append('\n')
        append("time: ").append(TIME_FORMAT.format(Instant.ofEpochMilli(header.atMillis))).append('\n')
        append("process age: ").append(header.processAgeSeconds).append(" s\n")
        append("thread: ").append(oneLine(header.threadName)).append('\n')
        append("--- exception ---\n")

        val seen: MutableSet<Throwable> = Collections.newSetFromMap(IdentityHashMap())
        var link: Throwable? = error
        var index = 0
        while (link != null && seen.add(link)) {
            if (index == CRASH_MAX_LINKS) {
                append("… cause chain truncated\n")
                break
            }
            if (index > 0) append("Caused by: ")
            append(link.javaClass.name)
            val message = link.message?.let(::oneLine)?.trim().orEmpty()
            if (message.isNotEmpty()) {
                append(": ")
                append(if (message.length > CRASH_MESSAGE_MAX_CHARS) message.take(CRASH_MESSAGE_MAX_CHARS) + "…" else message)
            }
            append('\n')
            val frames = link.stackTrace
            for (frame in frames.take(CRASH_FRAMES_PER_LINK)) append("    at ").append(frameText(frame)).append('\n')
            if (frames.size > CRASH_FRAMES_PER_LINK) append("    … ").append(frames.size - CRASH_FRAMES_PER_LINK).append(" more frames\n")
            link = link.cause
            index++
        }
    }
    return if (text.toByteArray(Charsets.UTF_8).size <= CRASH_LOG_MAX_BYTES) text else cutUtf8(text, CRASH_LOG_MAX_BYTES - TRUNCATED.length - 8) + TRUNCATED
}

private fun oneLine(s: String): String = s.replace(LINE_BREAKS, " ")

private fun frameText(frame: StackTraceElement): String {
    val file = frame.fileName
    val where = when {
        file == null -> "Unknown Source"
        frame.lineNumber >= 0 -> "$file:${frame.lineNumber}"
        else -> file
    }
    return "${frame.className}.${frame.methodName}($where)"
}

/** Schneidet [text] so, dass es hoechstens [maxBytes] Bytes in UTF-8 braucht, nie mitten in einem Zeichen (auch nicht in einem Ersatzpaar). */
internal fun cutUtf8(text: String, maxBytes: Int): String {
    var bytes = 0
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        val size = when {
            cp < 0x80 -> 1
            cp < 0x800 -> 2
            cp < 0x10000 -> 3
            else -> 4
        }
        if (bytes + size > maxBytes) break
        bytes += size
        i += Character.charCount(cp)
    }
    return text.substring(0, i)
}
