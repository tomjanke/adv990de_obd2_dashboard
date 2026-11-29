package de.adv990de.obd2.map

import de.adv990de.obd2.transfer.jsonDepthWithin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/*
 * Die Quelle der Karten: die Tagesbuilds der Protomaps-Basiskarte (OpenStreetMap-Daten, ODbL). **Die einzige Stelle**, die diese Adressen kennt: faellt die Quelle weg oder untersagt der
 * Anbieter den Abruf, aendert sich nur diese Datei. Es gibt keine feste Adresse (Tagesbuilds verschwinden nach einigen Tagen): die Liste der Builds steht unter [BUILDS_URL]; der juengste
 * Build mit einer Schema-Version [SUPPORTED_SCHEMA] (`4.x`) wird gelesen, ohne so einen Build gibt es keine Karte. Der Anbieter raet vom Direktverlinken der Tagesbuilds ab und nennt keine
 * Grenzen fuer Abrufe (Entwurf, Entscheidung des Nutzers vom 2026-11-29: auf eigenes Risiko).
 */

const val PROTOMAPS_BUILDS_URL = "https://build-metadata.protomaps.dev/builds.json"
const val PROTOMAPS_BUILD_BASE = "https://build.protomaps.com/"

/** Die Hauptversion des Schemas (Schichten, Namen, `kind`), fuer die `MapStyle` geschrieben ist. */
const val SUPPORTED_SCHEMA = "4."

/** So gross darf die Liste der Builds sein (echt: rund 15 KB). */
private const val MAX_BUILDS_BYTES = 1024 * 1024

/** So lange gilt ein gefundener Build, bevor die Liste neu gelesen wird. */
private const val BUILD_CACHE_MS = 24L * 60 * 60 * 1000

sealed interface ProtomapsBuild {
    data class Found(val key: String, val url: String, val version: String) : ProtomapsBuild

    /** Die Liste ist da, aber kein Build hat ein Schema, das wir zeichnen koennen. */
    data object Incompatible : ProtomapsBuild

    /** Die Liste ist nicht erreichbar oder unbrauchbar. */
    data object Unreachable : ProtomapsBuild
}

class ProtomapsSource(
    private val userAgent: String,
    private val buildsUrl: String = PROTOMAPS_BUILDS_URL,
    private val buildBase: String = PROTOMAPS_BUILD_BASE,
    private val now: () -> Long = System::currentTimeMillis,
    private val openConnection: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
) {
    private var cached: Pair<Long, ProtomapsBuild.Found>? = null

    /** Der juengste brauchbare Build. Ein Treffer gilt 24 Stunden; ein Fehler wird nie gemerkt. */
    suspend fun latest(): ProtomapsBuild {
        cached?.let { (at, build) -> if (now() - at in 0 until BUILD_CACHE_MS) return build }
        val bytes = fetch() ?: return ProtomapsBuild.Unreachable
        val result = parse(bytes)
        if (result is ProtomapsBuild.Found) cached = now() to result
        return result
    }

    private fun parse(bytes: ByteArray): ProtomapsBuild {
        val text = String(bytes, Charsets.UTF_8)
        if (!jsonDepthWithin(text)) return ProtomapsBuild.Unreachable
        val array = try { JSONArray(text) } catch (_: Exception) { return ProtomapsBuild.Unreachable }
        if (array.length() == 0) return ProtomapsBuild.Unreachable
        var best: Triple<String, String, String>? = null // key, version, sortKey
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val key = o.optString("key", "").takeIf { KEY.matches(it) } ?: continue
            val version = o.optString("version", "")
            if (!version.startsWith(SUPPORTED_SCHEMA)) continue
            if (best == null || key > best.first) best = Triple(key, version, key)
        }
        val b = best ?: return ProtomapsBuild.Incompatible
        return ProtomapsBuild.Found(b.first, buildBase + b.first, b.second)
    }

    private suspend fun fetch(): ByteArray? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = openConnection(URL(buildsUrl)).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode != 200) return@withContext null
            if (connection.contentLengthLong > MAX_BUILDS_BYTES) return@withContext null
            connection.inputStream.use { readBounded(it, MAX_BUILDS_BYTES) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun readBounded(input: java.io.InputStream, max: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > max) return null
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    private companion object {
        val KEY = Regex("""\d{8}\.pmtiles""")
    }
}

