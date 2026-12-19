package de.adv990de.obd2.crash

import java.io.File
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Ein gespeicherter Absturzbericht: Dateiname (zugleich seine Kennung), Zeitpunkt des Absturzes und Groesse. */
data class CrashLogEntry(val name: String, val atMillis: Long, val sizeBytes: Long)

private val NAME = Regex("""^crash_(\d{4})(\d{2})(\d{2})T(\d{2})(\d{2})(\d{2})(\d{3})Z(?:-(\d+))?\.txt$""")
private val TMP_NAME = Regex("""^crash_\d{8}T\d{9}Z(?:-\d+)?\.txt\.tmp$""")
private val NAME_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmssSSS").withZone(ZoneOffset.UTC)

/** `crash_<UTC yyyyMMdd'T'HHmmssSSS>Z.txt`, bei Kollision `-1`, `-2` … vor `.txt`. */
fun crashLogFileName(atMillis: Long, attempt: Int = 0): String =
    "crash_" + NAME_TIME.format(java.time.Instant.ofEpochMilli(atMillis)) + "Z" + (if (attempt > 0) "-$attempt" else "") + ".txt"

/** Ob [name] ein Berichtsname ist — die einzige Form, die der Speicher liest oder loescht (kein Pfad, keine fremde Datei). */
fun isCrashLogName(name: String): Boolean = NAME.matches(name)

/** Der Zeitpunkt aus dem Namen, `null`, wenn es kein Berichtsname ist. */
fun crashLogTimeMillis(name: String): Long? {
    val m = NAME.matchEntire(name)?.groupValues ?: return null
    return try {
        LocalDateTime.of(m[1].toInt(), m[2].toInt(), m[3].toInt(), m[4].toInt(), m[5].toInt(), m[6].toInt(), m[7].toInt() * 1_000_000)
            .toInstant(ZoneOffset.UTC).toEpochMilli()
    } catch (_: java.time.DateTimeException) {
        null
    }
}

private fun crashLogAttempt(name: String): Int = NAME.matchEntire(name)?.groupValues?.get(8)?.toIntOrNull() ?: 0

/**
 * Der Ordner mit den Absturzberichten: eine Textdatei je Absturz, hoechstens [MAX_FILES], jede hoechstens [MAX_BYTES], aelter als 30 Tage
 * entfernt [purge]. Geschrieben wird in eine `.tmp`-Datei und dann umbenannt — nie eine halbe Datei als Bericht. [write] wirft nie (der Aufrufer
 * ist ein sterbender Prozess); alles andere liest und loescht nur Dateien mit einem Berichtsnamen.
 */
class CrashLogStore(private val dir: File, private val clock: () -> Long) {

    /** Schreibt [text] als neuen Bericht zum Zeitpunkt [atMillis]; liefert den Dateinamen oder `null`, wenn es nicht ging. */
    fun write(text: String, atMillis: Long): String? = try {
        if (!dir.isDirectory && !dir.mkdirs()) {
            null
        } else {
            val name = (0 until MAX_ATTEMPTS).map { crashLogFileName(atMillis, it) }.firstOrNull { !File(dir, it).exists() }
            if (name == null) {
                null
            } else {
                val target = File(dir, name)
                val tmp = File(dir, "$name.tmp")
                try {
                    tmp.writeBytes(cutUtf8(text, MAX_BYTES).toByteArray(Charsets.UTF_8))
                    if (tmp.renameTo(target)) {
                        trim()
                        name
                    } else {
                        tmp.delete()
                        null
                    }
                } catch (t: Throwable) {
                    tmp.delete()
                    throw t
                }
            }
        }
    } catch (_: Throwable) {
        null
    }

    /** Die Berichte, der neueste zuerst. */
    fun list(): List<CrashLogEntry> {
        val files = try { dir.listFiles() } catch (_: SecurityException) { null } ?: return emptyList()
        return files.asSequence()
            .filter { it.isFile && isCrashLogName(it.name) }
            .mapNotNull { f -> crashLogTimeMillis(f.name)?.let { CrashLogEntry(f.name, it, f.length()) } }
            .sortedWith(compareByDescending<CrashLogEntry> { it.atMillis }.thenByDescending { crashLogAttempt(it.name) })
            .toList()
    }

    fun read(name: String): String? {
        if (!isCrashLogName(name)) return null
        val file = File(dir, name)
        return try { if (file.isFile) file.readText(Charsets.UTF_8) else null } catch (_: Exception) { null }
    }

    fun delete(name: String): Boolean {
        if (!isCrashLogName(name)) return false
        val file = File(dir, name)
        return try { file.isFile && file.delete() } catch (_: Exception) { false }
    }

    fun deleteAll() {
        list().forEach { delete(it.name) }
    }

    /** Entfernt Berichte aelter als [maxAgeMs] und liegen gebliebene `.tmp`-Dateien, die niemand mehr schreibt (aelter als eine Minute). */
    fun purge(maxAgeMs: Long = MAX_AGE_MS) {
        val now = clock()
        list().filter { it.atMillis < now - maxAgeMs }.forEach { delete(it.name) }
        val files = try { dir.listFiles() } catch (_: SecurityException) { null } ?: return
        files.filter { it.isFile && TMP_NAME.matches(it.name) && it.lastModified() < now - STALE_TMP_MS }
            .forEach { runCatching { it.delete() } }
    }

    private fun trim() {
        list().drop(MAX_FILES).forEach { delete(it.name) }
    }

    companion object {
        const val MAX_FILES = 5
        const val MAX_BYTES = CRASH_LOG_MAX_BYTES
        const val MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000
        private const val STALE_TMP_MS = 60_000L
        private const val MAX_ATTEMPTS = 100
    }
}
