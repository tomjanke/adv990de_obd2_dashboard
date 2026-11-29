package de.adv990de.obd2.map

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/*
 * Die Kartendateien der Tracks: je Track eine PMTiles-Datei `track_<id>.pmtiles` im Ordner [TrackMapStore.dir]. Dieser Teil kennt kein Android (nur Dateien), damit jede Regel mit echten Dateien
 * JVM-getestet ist; den Zustand (wartet, laedt, fertig, gescheitert) fuehrt der `TrackMapDownloader`. Der Dateiname ist **persistierter Zustand, nie aendern**.
 */

/** Der Dateiname der Karte eines Tracks. */
fun trackMapFileName(trackId: Long) = "track_$trackId.pmtiles"

private val MAP_FILE = Regex("""track_(\d+)\.pmtiles(\.tmp)?""")

/** So viele geoeffnete Karten halten wir zugleich (Ansicht, Nachfahren und HUD brauchen hoechstens drei verschiedene). */
private const val OPEN_MAPS = 4

class TrackMapStore(
    val dir: File,
    // Nur eine untere Schranke: die App behauptet nie mehr freien Platz, als da ist.
    @android.annotation.SuppressLint("UsableSpace")
    private val usableSpace: () -> Long = { dir.usableSpace },
) {
    private val lock = Mutex()
    private val open = object : LinkedHashMap<Long, Pair<FileSource, PmTilesArchive>>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, Pair<FileSource, PmTilesArchive>>): Boolean {
            val drop = size > OPEN_MAPS
            if (drop) eldest.value.first.close()
            return drop
        }
    }

    fun file(trackId: Long) = File(dir, trackMapFileName(trackId))

    /** Die Zwischendatei, in die der Download schreibt; erst [commit] macht sie zur Karte. */
    fun tempFile(trackId: Long) = File(dir, trackMapFileName(trackId) + ".tmp")

    /** Der freie Platz im Ordner (die Ordner werden dafuer angelegt, sonst meldet `usableSpace` fuer einen fehlenden Pfad 0). */
    fun freeBytes(): Long {
        dir.mkdirs()
        return usableSpace()
    }

    /** Legt den Ordner an (Voraussetzung fuer jedes Schreiben); `false`, wenn das nicht geht. */
    fun prepare(): Boolean = dir.isDirectory || dir.mkdirs()

    /**
     * Macht die fertige Zwischendatei zur Karte des Tracks (atomar ersetzend) und prueft sie: ist sie keine lesbare Vektorkarte, wird sie geloescht und es gibt `null`. Eine bisherige Karte wird
     * erst nach dem Ersetzen ersetzt; ein offener Leser darauf wird geschlossen.
     */
    suspend fun commit(trackId: Long): MapInfo? = lock.withLock {
        withContext(Dispatchers.IO) {
            val tmp = tempFile(trackId)
            if (!tmp.isFile) return@withContext null
            val info = inspectFile(tmp)
            if (info == null) {
                tmp.delete()
                return@withContext null
            }
            closeOpen(trackId)
            try {
                Files.move(tmp.toPath(), file(trackId).toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (e: IOException) {
                tmp.delete()
                return@withContext null
            }
            info.copy(bytes = file(trackId).length())
        }
    }

    /** Was fuer den Track da ist: die Angaben seiner Karte oder `null` (keine oder kaputte Datei; eine kaputte wird geloescht). */
    suspend fun inspect(trackId: Long): MapInfo? = lock.withLock {
        withContext(Dispatchers.IO) {
            val f = file(trackId)
            if (!f.isFile) return@withContext null
            inspectFile(f) ?: run {
                closeOpen(trackId)
                f.delete()
                null
            }
        }
    }

    /** Der Leser der Karte des Tracks fuer den Zeichner oder `null`. Wird zwischengespeichert (hoechstens [OPEN_MAPS]); Loeschen und Ersetzen schliessen ihn. */
    suspend fun archive(trackId: Long): PmTilesArchive? = lock.withLock {
        open[trackId]?.let { return it.second }
        withContext(Dispatchers.IO) {
            val f = file(trackId)
            if (!f.isFile) return@withContext null
            val source = try { FileSource(f) } catch (e: IOException) { return@withContext null }
            val archive = PmTilesArchive.open(source)
            if (archive == null || !archive.supported) { source.close(); return@withContext null }
            open[trackId] = source to archive
            archive
        }
    }

    /** Loescht die Karte des Tracks und eine liegengebliebene Zwischendatei. */
    suspend fun delete(trackId: Long) = lock.withLock {
        withContext(Dispatchers.IO) {
            closeOpen(trackId)
            file(trackId).delete()
            tempFile(trackId).delete()
        }
    }

    /** Die Ids der Tracks, zu denen eine fertige Karte im Ordner liegt (ohne Zwischendateien). */
    suspend fun mapIds(): Set<Long> = withContext(Dispatchers.IO) {
        dir.listFiles().orEmpty().mapNotNull { f -> MAP_FILE.matchEntire(f.name)?.takeIf { it.groupValues[2].isEmpty() && f.isFile }?.groupValues?.get(1)?.toLongOrNull() }.toSet()
    }

    /** Loescht jede Datei des Ordners, die zu keinem der [trackIds] gehoert (auch Zwischendateien aller Tracks, die gerade nicht laden: der Aufrufer ruft es vor dem ersten Download). */
    suspend fun cleanUp(trackIds: Set<Long>, keepTemp: Set<Long> = emptySet()) = lock.withLock {
        withContext(Dispatchers.IO) {
            for (f in dir.listFiles().orEmpty()) {
                val m = MAP_FILE.matchEntire(f.name)
                if (m == null) continue // keine unserer Dateien: nie anfassen
                val id = m.groupValues[1].toLongOrNull()
                val isTemp = m.groupValues[2].isNotEmpty()
                val remove = id == null || id !in trackIds || (isTemp && id !in keepTemp)
                if (remove) {
                    id?.let { closeOpen(it) }
                    f.delete()
                }
            }
        }
    }

    private fun closeOpen(trackId: Long) {
        open.remove(trackId)?.first?.close()
    }

    private suspend fun inspectFile(f: File): MapInfo? {
        val source = try { FileSource(f) } catch (e: IOException) { return null }
        source.use {
            val archive = PmTilesArchive.open(source) ?: return null
            if (!archive.supported) return null
            val (name, attribution) = parseMetadata(archive.metadataJson())
            val h = archive.header
            return MapInfo(name, attribution, h.minLon, h.minLat, h.maxLon, h.maxLat, h.minZoom, h.maxZoom, f.length())
        }
    }
}

/** Loescht die alte Einzel-Karte der frueheren Einstellung („Karte“), falls sie noch da ist: `files/map/` mit `map.pmtiles` und `map.pmtiles.tmp`; danach den Ordner, wenn er leer ist. */
fun removeLegacyMap(legacyDir: File) {
    for (name in listOf("map.pmtiles", "map.pmtiles.tmp")) File(legacyDir, name).delete()
    if (legacyDir.isDirectory && legacyDir.list().isNullOrEmpty()) legacyDir.delete()
}
