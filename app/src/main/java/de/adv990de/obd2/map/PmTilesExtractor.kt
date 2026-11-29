package de.adv990de.obd2.map

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicInteger

/*
 * Der Auszug einer Kartendatei aus einer grossen Quelle (der Protomaps-Planetendatei): fuer die Kacheln eines Planes ([planTrackTiles]) liest er die Verzeichniseintraege, fasst zusammenhaengende
 * Bereiche der Quelle zu wenigen Abrufen zusammen, laedt sie (hoechstens [ExtractLimits.parallel] zugleich) und schreibt eine eigene PMTiles-Datei ([buildPmTilesPrefix]). Dasselbe tut
 * `pmtiles extract`; das Werkzeug ist der Massstab fuer Kachelzahl und Groesse (Memory `map-integration-2026-11-22`).
 */

/** Die Grenzen eines Auszugs: [maxBytes] fuer die ganze Datei (meine Wahl: 1 GiB), Luecke und Abrufgroesse beim Zusammenfassen, Zahl gleichzeitiger Abrufe. */
data class ExtractLimits(
    val maxBytes: Long = 1L shl 30,
    val maxGapBytes: Int = 64 * 1024,
    val maxChunkBytes: Int = 8 * 1024 * 1024,
    val parallel: Int = 2,
)

enum class ExtractFailure {
    /** Die Quelle ist keine lesbare Vektor-PMTiles-Datei (oder gzip/keine Packung fehlt). */
    UNSUPPORTED_SOURCE,

    /** Keine einzige geplante Kachel steht in der Quelle. */
    NO_TILES,

    /** Die Quelle liest nicht (Netz weg, Fehler) oder liefert fuer weit mehr als einen kleinen Teil der Kacheln nichts. */
    SOURCE_UNREADABLE,

    /** Die Zieldatei laesst sich nicht schreiben (kein Platz, kein Zugriff). */
    WRITE_FAILED,
}

sealed interface ExtractResult {
    /** Die Datei ist geschrieben: [tiles] Kacheln (darunter doppelte Daten nur einmal im Datenabschnitt), [missing] geplante Kacheln fehlten in der Quelle, [bytes] die Groesse der Datei. */
    data class Done(val tiles: Int, val missing: Int, val bytes: Long) : ExtractResult

    /** Die Datei wuerde [bytes] gross; es wurde nichts geladen und nichts geschrieben. */
    data class TooLarge(val bytes: Long) : ExtractResult

    data class Failed(val reason: ExtractFailure) : ExtractResult
}

/** Fehlen mehr als so viele Kacheln des Planes in der Quelle, gilt die Quelle als unlesbar (eine hohle Karte waere schlimmer als keine). */
private const val MAX_MISSING_SHARE = 0.2

private class ExtractAbort(val reason: ExtractFailure) : RuntimeException()

/**
 * Schreibt die Kacheln von [plan] aus [source] nach [target]. [onProgress] meldet (geladene Abrufe, alle Abrufe) — von wechselnden Threads, es muss also sicher sein. Bei einem Fehler oder
 * einem Abbruch (die Ausnahme der Coroutine geht durch) bleibt **keine** Datei zurueck.
 */
suspend fun extractTrackMap(
    source: PmTilesArchive,
    plan: TilePlanResult.Plan,
    target: File,
    limits: ExtractLimits = ExtractLimits(),
    onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
): ExtractResult = withContext(Dispatchers.IO) {
    if (!source.supported) return@withContext ExtractResult.Failed(ExtractFailure.UNSUPPORTED_SOURCE)
    var success = false
    try {
        // 1. Die Eintraege der geplanten Kacheln (in Reihenfolge der Kennung, wie der Plan sie liefert).
        class Found(val id: Long, val z: Int, val srcOffset: Long, val length: Long)
        val found = ArrayList<Found>(plan.tiles.size)
        var missing = 0
        for ((i, key) in plan.tiles.withIndex()) {
            ensureActive()
            val e = source.entry(key)
            if (e == null || e.length <= 0 || e.length > MAX_TILE_BYTES) missing++ else found += Found(plan.ids[i], key.z, e.offset, e.length)
        }
        if (found.isEmpty()) return@withContext ExtractResult.Failed(ExtractFailure.NO_TILES)
        if (missing > plan.tiles.size * MAX_MISSING_SHARE) return@withContext ExtractResult.Failed(ExtractFailure.SOURCE_UNREADABLE)

        // 2. Das Layout: gleiche Daten der Quelle (Meer) stehen nur einmal in der Datei, in der Reihenfolge ihres ersten Auftretens.
        val outOffsetOf = HashMap<Pair<Long, Long>, Long>()
        val entries = ArrayList<PmEntry>(found.size)
        var total = 0L
        class Distinct(val srcOffset: Long, val length: Long, val outOffset: Long)
        val distinct = ArrayList<Distinct>()
        for (f in found) {
            val k = f.srcOffset to f.length
            val out = outOffsetOf.getOrPut(k) {
                val o = total
                total += f.length
                distinct += Distinct(f.srcOffset, f.length, o)
                o
            }
            entries += PmEntry(f.id, out, f.length, 1)
        }
        if (total > limits.maxBytes) return@withContext ExtractResult.TooLarge(total)

        val prefix = buildPmTilesPrefix(
            entries, total, source.metadataJson() ?: "{}",
            minZoom = found.minOf { it.z }, maxZoom = found.maxOf { it.z },
            minLon = plan.minLon, minLat = plan.minLat, maxLon = plan.maxLon, maxLat = plan.maxLat,
        )

        // 3. Die Abrufe: Eintraege nach Lage in der Quelle, zusammenhaengende zu einem Abruf.
        val byPlace = distinct.sortedBy { it.srcOffset }
        val chunks = ArrayList<List<Distinct>>()
        var current = ArrayList<Distinct>()
        var start = 0L
        var end = 0L
        for (d in byPlace) {
            if (current.isNotEmpty() && (d.srcOffset - end > limits.maxGapBytes || d.srcOffset + d.length - start > limits.maxChunkBytes)) {
                chunks += current
                current = ArrayList()
            }
            if (current.isEmpty()) {
                start = d.srcOffset
                end = d.srcOffset + d.length
            } else {
                end = maxOf(end, d.srcOffset + d.length)
            }
            current += d
        }
        if (current.isNotEmpty()) chunks += current

        // 4. Laden und an die richtige Stelle schreiben.
        val raf = try {
            RandomAccessFile(target, "rw").also { it.setLength(0) }
        } catch (e: IOException) {
            return@withContext ExtractResult.Failed(ExtractFailure.WRITE_FAILED)
        }
        raf.use { file ->
            val channel = file.channel
            try {
                channel.write(ByteBuffer.wrap(prefix), 0)
            } catch (e: IOException) {
                return@withContext ExtractResult.Failed(ExtractFailure.WRITE_FAILED)
            }
            val done = AtomicInteger(0)
            onProgress(0, chunks.size)
            try {
                coroutineScope {
                    val permits = Semaphore(limits.parallel.coerceAtLeast(1))
                    chunks.map { chunk ->
                        async {
                            permits.withPermit {
                                ensureActive()
                                val from = chunk.first().srcOffset
                                val to = chunk.maxOf { it.srcOffset + it.length }
                                val bytes = source.readTileData(from, (to - from).toInt()) ?: throw ExtractAbort(ExtractFailure.SOURCE_UNREADABLE)
                                try {
                                    for (d in chunk) {
                                        val at = (d.srcOffset - from).toInt()
                                        channel.write(ByteBuffer.wrap(bytes, at, d.length.toInt()), prefix.size + d.outOffset)
                                    }
                                } catch (e: IOException) {
                                    throw ExtractAbort(ExtractFailure.WRITE_FAILED)
                                }
                                onProgress(done.incrementAndGet(), chunks.size)
                            }
                        }
                    }.awaitAll()
                }
            } catch (e: ExtractAbort) {
                return@withContext ExtractResult.Failed(e.reason)
            }
        }
        success = true
        ExtractResult.Done(tiles = entries.size, missing = missing, bytes = prefix.size + total)
    } finally {
        if (!success) target.delete()
    }
}
