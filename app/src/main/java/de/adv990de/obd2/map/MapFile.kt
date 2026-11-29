package de.adv990de.obd2.map

import de.adv990de.obd2.transfer.jsonDepthWithin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption

/*
 * Was die Kartendateien der Tracks gemeinsam brauchen: die Angaben zu einer Karte ([MapInfo]), eine Quelle auf einer Datei ([FileSource]) und das Lesen der Metadaten. Ohne Android (nur Dateien).
 */

/** Was wir ueber die Karte eines Tracks wissen. Orte in Grad. [name] und [attribution] stammen aus den Metadaten der Datei und koennen fehlen. */
data class MapInfo(
    val name: String?,
    val attribution: String?,
    val minLon: Double,
    val minLat: Double,
    val maxLon: Double,
    val maxLat: Double,
    val minZoom: Int,
    val maxZoom: Int,
    val bytes: Long,
)

/** So viel freier Platz bleibt mindestens uebrig, wenn eine Karte geladen wird. */
const val MAP_SPACE_MARGIN_BYTES = 64L * 1024 * 1024

/** Eine [RandomAccessSource] auf einer Datei; Lesen ist ueber einen Kanal mit fester Lage unabhaengig von anderen Lesern. [close] gibt die Datei frei, danach liefert [read] `null`. */
class FileSource(file: File) : RandomAccessSource, Closeable {
    private val channel: FileChannel = FileChannel.open(file.toPath(), StandardOpenOption.READ)

    override suspend fun read(offset: Long, length: Int): ByteArray? = withContext(Dispatchers.IO) {
        if (offset < 0 || length < 0) return@withContext null
        try {
            // Die Aufrufer begrenzen [length] (hoechstens eine Kachel oder ein Verzeichnis); ein Bereich ausserhalb der Datei endet am Dateiende mit `null`.
            val buffer = ByteBuffer.allocate(length)
            var position = offset
            while (buffer.hasRemaining()) {
                val n = channel.read(buffer, position)
                if (n < 0) return@withContext null
                position += n
            }
            buffer.array()
        } catch (e: IOException) {
            null // auch eine geschlossene Datei (ClosedChannelException ist eine IOException)
        }
    }

    override fun close() {
        try { channel.close() } catch (_: IOException) { }
    }
}

/** Name und Namensnennung aus den Metadaten (JSON); `null`, wenn sie fehlen oder der Text kein JSON-Objekt ist. */
internal fun parseMetadata(json: String?): Pair<String?, String?> {
    if (json == null || !jsonDepthWithin(json)) return null to null
    return try {
        val o = JSONObject(json)
        fun text(key: String) = if (o.has(key) && !o.isNull(key)) o.optString(key).trim().takeIf { it.isNotEmpty() } else null
        text("name") to text("attribution")
    } catch (e: JSONException) {
        null to null
    }
}
