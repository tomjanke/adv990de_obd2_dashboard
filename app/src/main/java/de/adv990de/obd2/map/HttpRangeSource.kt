package de.adv990de.obd2.map

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/*
 * Eine Quelle aus dem Netz: liest Bereiche einer grossen Datei per HTTP `Range` (die Protomaps-Planetendatei hat rund 140 GB und wird nie ganz geladen). Bewusst ohne Netzwerk-Bibliothek
 * (wie `OpenMeteoApi`): `HttpURLConnection` genuegt. Nur `https`; die Antwort muss `206 Partial Content` mit genau dem angefragten Bereich sein — ignoriert der Server `Range` (Antwort 200), wird
 * **nichts gelesen** (sonst waere es ein Download der ganzen Datei).
 *
 * Gegenueber dem Dritten gilt (Entwurf „Karte je Track“): `User-Agent` nennt nur Name und Version der App, `Accept-Encoding: identity` (die Kacheln sind schon gepackt), Wiederholungen
 * mit Wartezeit, ein `429`/`503` mit `Retry-After` wird beachtet (hoechstens [MAX_RETRY_AFTER_S] Sekunden), danach wird aufgegeben.
 */

/** So lange wartet die Quelle hoechstens auf `Retry-After`; verlangt der Server mehr, gibt der Abruf auf (der naechste Ausloeser versucht es neu). */
const val MAX_RETRY_AFTER_S = 60L

/** Die Wartezeiten vor den Wiederholungen: drei Wiederholungen nach dem ersten Versuch. */
val DEFAULT_RETRY_DELAYS_MS: List<Long> = listOf(1_000L, 4_000L, 16_000L)

class HttpRangeSource(
    private val url: String,
    private val userAgent: String,
    private val retryDelaysMs: List<Long> = DEFAULT_RETRY_DELAYS_MS,
    private val sleep: suspend (Long) -> Unit = { delay(it) },
    private val openConnection: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
) : RandomAccessSource {

    private sealed interface Attempt {
        class Ok(val bytes: ByteArray) : Attempt
        /** Wiederholbar (Fehler, kurze Antwort, 5xx); [waitMs] aus `Retry-After`, sonst `null`. */
        class Retry(val waitMs: Long?) : Attempt
        /** Endgueltig (Server ignoriert `Range`, 416, `Retry-After` zu lang, 4xx). */
        data object Fail : Attempt
    }

    override suspend fun read(offset: Long, length: Int): ByteArray? {
        if (length == 0) return ByteArray(0)
        if (offset < 0 || length < 0) return null
        var attempt = 0
        while (true) {
            when (val r = fetchOnce(offset, length)) {
                is Attempt.Ok -> return r.bytes
                is Attempt.Fail -> return null
                is Attempt.Retry -> {
                    if (attempt >= retryDelaysMs.size) return null
                    sleep(r.waitMs ?: retryDelaysMs[attempt])
                    attempt++
                }
            }
        }
    }

    private suspend fun fetchOnce(offset: Long, length: Int): Attempt = suspendCancellableCoroutine { cont ->
        val connection = try {
            openConnection(URL(url)).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Range", "bytes=$offset-${offset + length - 1}")
            }
        } catch (e: IOException) {
            cont.resume(Attempt.Retry(null))
            return@suspendCancellableCoroutine
        }
        // Blockierende Ein-/Ausgabe laesst sich nicht unterbrechen; das Schliessen der Verbindung beendet sie.
        cont.invokeOnCancellation { connection.disconnect() }
        Dispatchers.IO.asExecutor().execute {
            try {
                val result = read(connection, offset, length)
                if (cont.isActive) cont.resume(result)
            } catch (e: CancellationException) {
                if (cont.isActive) cont.resumeWithException(e)
            } catch (e: IOException) {
                if (cont.isActive) cont.resume(Attempt.Retry(null))
            } catch (e: Throwable) {
                if (cont.isActive) cont.resumeWithException(e)
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun read(connection: HttpURLConnection, offset: Long, length: Int): Attempt {
        when (connection.responseCode) {
            206 -> Unit
            // Der Server ignoriert Range: nichts lesen, nie die ganze Datei laden.
            200 -> return Attempt.Fail
            429, 503 -> {
                val seconds = connection.getHeaderField("Retry-After")?.trim()?.toLongOrNull()
                return when {
                    seconds == null -> Attempt.Retry(null)
                    seconds > MAX_RETRY_AFTER_S -> Attempt.Fail
                    else -> Attempt.Retry(seconds.coerceAtLeast(0) * 1_000L)
                }
            }
            in 500..599 -> return Attempt.Retry(null)
            // 416 (Bereich ausserhalb der Datei) und jede andere Antwort (4xx): endgueltig.
            else -> return Attempt.Fail
        }
        // Der Bereich muss der angefragte sein.
        val range = connection.getHeaderField("Content-Range")
        val start = range?.substringAfter("bytes ", "")?.substringBefore('-', "")?.toLongOrNull()
        if (start != offset) return Attempt.Retry(null)
        if (connection.contentLengthLong != -1L && connection.contentLengthLong != length.toLong()) return Attempt.Retry(null)
        val bytes = connection.inputStream.use { readExactly(it, length) } ?: return Attempt.Retry(null)
        return Attempt.Ok(bytes)
    }

    /** Liest genau [length] Bytes; `null`, wenn der Strom kuerzer oder laenger ist. */
    private fun readExactly(input: InputStream, length: Int): ByteArray? {
        val out = ByteArrayOutputStream(length)
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > length) return null
            out.write(buffer, 0, n)
        }
        return if (total == length) out.toByteArray() else null
    }
}
