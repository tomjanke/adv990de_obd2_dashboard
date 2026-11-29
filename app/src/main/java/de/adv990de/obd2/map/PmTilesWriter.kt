package de.adv990de.obd2.map

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

/*
 * Ein Schreiber fuer PMTiles v3 (Spezifikation: github.com/protomaps/PMTiles, spec/v3/spec.md, Anhang A). Er schreibt nur den **Anfang** der Datei — Kopf, Wurzelverzeichnis, Metadaten und
 * Blattverzeichnisse; die Kacheldaten haengt der Aufrufer danach in der Reihenfolge der Versaetze an (sie sind gross und liegen nie im Speicher). Die Datei ist geordnet (`clustered`), die
 * Verzeichnisse und Metadaten sind gzip-gepackt, die Kacheln muessen es auch sein (der Schreiber packt sie nicht; sie kommen unveraendert aus der Quelle).
 */

/** So gross darf Kopf plus gepacktes Wurzelverzeichnis sein: die Spezifikation verlangt, dass beides in die ersten 16 384 Byte passt. */
internal const val PM_ROOT_BUDGET_BYTES = 16_384

/** Die Zahl der Eintraege im ersten Versuch je Blattverzeichnis; passt das Wurzelverzeichnis dann nicht, wird sie verdoppelt. */
private const val FIRST_LEAF_ENTRIES = 4_096

/** Die Zahl der Bytes des Kopfes. */
private const val PM_HEADER_BYTES = 127

/**
 * Der Anfang einer PMTiles-Datei fuer die Kacheln [entries]: Kopf, Wurzel, Metadaten, Blattverzeichnisse. Danach folgen [tileDataLength] Bytes Kacheldaten.
 *
 * [entries] haben je genau **eine** Kachel (`runLength` 1), steigende Kennungen und Versaetze **im Kacheldatenabschnitt** (0 am Anfang). Zwei Kacheln duerfen auf dieselben Daten zeigen
 * (gleicher Versatz und gleiche Laenge, etwa Meer): der Schreiber fasst aufeinanderfolgende solche Kennungen zu einem Eintrag mit Lauflaenge zusammen. [metadataJson] ist der Text der
 * Metadaten (JSON). Die Grenzen sind in Grad.
 */
internal fun buildPmTilesPrefix(
    entries: List<PmEntry>,
    tileDataLength: Long,
    metadataJson: String,
    minZoom: Int,
    maxZoom: Int,
    minLon: Double,
    minLat: Double,
    maxLon: Double,
    maxLat: Double,
): ByteArray {
    require(entries.isNotEmpty()) { "no tiles" }
    require(minZoom in 0..maxZoom && maxZoom <= MAX_TILE_ZOOM) { "zoom range" }
    var last = -1L
    for (e in entries) {
        require(e.runLength == 1L) { "one tile per entry" }
        require(e.tileId > last) { "tile ids must ascend" }
        require(e.offset >= 0 && e.length > 0 && e.offset <= tileDataLength && e.length <= tileDataLength - e.offset) { "entry outside the tile data" }
        last = e.tileId
    }
    val merged = mergeRuns(entries)
    val contents = entries.map { it.offset }.distinct().size.toLong()

    var leafEntries = FIRST_LEAF_ENTRIES
    var root = gzip(serializeDirectory(merged))
    var leaves = ByteArray(0)
    if (root.size + PM_HEADER_BYTES > PM_ROOT_BUDGET_BYTES) {
        while (true) {
            val packedLeaves = merged.chunked(leafEntries).map { gzip(serializeDirectory(it)) }
            val pointers = ArrayList<PmEntry>(packedLeaves.size)
            var offset = 0L
            merged.chunked(leafEntries).forEachIndexed { i, chunk ->
                pointers += PmEntry(chunk.first().tileId, offset, packedLeaves[i].size.toLong(), 0)
                offset += packedLeaves[i].size
            }
            root = gzip(serializeDirectory(pointers))
            leaves = packedLeaves.fold(ByteArray(0)) { acc, b -> acc + b }
            if (root.size + PM_HEADER_BYTES <= PM_ROOT_BUDGET_BYTES || pointers.size == 1) break
            leafEntries *= 2
        }
    }
    val metadata = gzip(metadataJson.toByteArray(Charsets.UTF_8))

    val rootOffset = PM_HEADER_BYTES.toLong()
    val metadataOffset = rootOffset + root.size
    val leafOffset = metadataOffset + metadata.size
    val dataOffset = leafOffset + leaves.size
    val out = ByteArrayOutputStream(dataOffset.toInt())
    out.write("PMTiles".toByteArray(Charsets.US_ASCII))
    out.write(3)
    for (v in listOf(rootOffset, root.size.toLong(), metadataOffset, metadata.size.toLong(), leafOffset, leaves.size.toLong(), dataOffset, tileDataLength)) writeLe(out, v, 8)
    writeLe(out, entries.size.toLong(), 8) // addressed tiles
    writeLe(out, merged.size.toLong(), 8) // tile entries
    writeLe(out, contents, 8) // tile contents
    out.write(1) // clustered
    out.write(2) // internal compression: gzip
    out.write(2) // tile compression: gzip
    out.write(1) // tile type: MVT
    out.write(minZoom)
    out.write(maxZoom)
    writeLe(out, degreesToInt(minLon), 4)
    writeLe(out, degreesToInt(minLat), 4)
    writeLe(out, degreesToInt(maxLon), 4)
    writeLe(out, degreesToInt(maxLat), 4)
    out.write(minZoom) // center zoom
    writeLe(out, degreesToInt((minLon + maxLon) / 2), 4)
    writeLe(out, degreesToInt((minLat + maxLat) / 2), 4)
    check(out.size() == PM_HEADER_BYTES) { "header is ${out.size()} bytes" }
    out.write(root)
    out.write(metadata)
    out.write(leaves)
    return out.toByteArray()
}

/** Fasst Eintraege mit aufeinanderfolgenden Kennungen und denselben Daten zu einem Eintrag mit Lauflaenge zusammen. */
private fun mergeRuns(entries: List<PmEntry>): List<PmEntry> {
    val out = ArrayList<PmEntry>(entries.size)
    for (e in entries) {
        val prev = out.lastOrNull()
        if (prev != null && prev.tileId + prev.runLength == e.tileId && prev.offset == e.offset && prev.length == e.length) {
            out[out.size - 1] = prev.copy(runLength = prev.runLength + 1)
        } else {
            out += e
        }
    }
    return out
}

/** Ein Verzeichnis nach Anhang A: Anzahl, Kennungen (Differenzen), Lauflaengen, Laengen, Versaetze (0 = schliesst an den vorigen Eintrag an, sonst Versatz + 1). */
internal fun serializeDirectory(entries: List<PmEntry>): ByteArray {
    val out = ByteArrayOutputStream()
    writeVarint(out, entries.size.toLong())
    var last = 0L
    for (e in entries) {
        writeVarint(out, e.tileId - last)
        last = e.tileId
    }
    for (e in entries) writeVarint(out, e.runLength)
    for (e in entries) writeVarint(out, e.length)
    var next = 0L
    entries.forEachIndexed { i, e ->
        if (i > 0 && e.offset == next) writeVarint(out, 0) else writeVarint(out, e.offset + 1)
        next = e.offset + e.length
    }
    return out.toByteArray()
}

private fun writeVarint(out: ByteArrayOutputStream, value: Long) {
    var v = value
    while (v >= 0x80) {
        out.write(((v and 0x7F) or 0x80).toInt())
        v = v ushr 7
    }
    out.write(v.toInt())
}

private fun writeLe(out: ByteArrayOutputStream, value: Long, bytes: Int) {
    for (i in 0 until bytes) out.write(((value ushr (8 * i)) and 0xFF).toInt())
}

private fun degreesToInt(deg: Double): Long = Math.round(deg * 10_000_000.0)

private fun gzip(bytes: ByteArray): ByteArray {
    val out = ByteArrayOutputStream()
    GZIPOutputStream(out).use { it.write(bytes) }
    return out.toByteArray()
}
