package de.adv990de.obd2.map

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

/**
 * Ein Zwischenspeicher fuer die Strassenindizes der Kacheln (am Gedaechtnis hoechstens [capacity], die am laengsten nicht gefragte fliegt raus). Eine Kachel wird nie zweimal zugleich geladen;
 * das Laden laeuft in [scope] und wird vom Abbruch eines Fragenden **nicht** mitabgebrochen (der naechste fragt dieselbe Kachel). Eine Kachel, die es nicht gibt oder deren [loader] scheitert, ist
 * als „leer“ (`null`) gemerkt und wird nicht erneut geladen.
 */
class StreetIndexCache(
    private val scope: CoroutineScope,
    private val capacity: Int = STREET_INDEX_CACHE_SIZE,
    private val loader: suspend (TileKey) -> RoadIndex?,
) {
    private val lock = Any()
    private val done = object : LinkedHashMap<TileKey, RoadIndex?>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<TileKey, RoadIndex?>) = size > capacity
    }
    private val inflight = HashMap<TileKey, Deferred<RoadIndex?>>()

    /** Der Index der Kachel [key]; `null`, wenn es sie nicht gibt oder sie nicht lesbar war. */
    suspend fun get(key: TileKey): RoadIndex? {
        val pending = synchronized(lock) {
            if (done.containsKey(key)) return done[key]
            inflight.getOrPut(key) {
                scope.async {
                    val index = try {
                        loader(key)
                    } catch (e: CancellationException) {
                        synchronized(lock) { inflight.remove(key) }
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                    synchronized(lock) {
                        done[key] = index
                        inflight.remove(key)
                    }
                    index
                }
            }
        }
        return pending.await()
    }
}

/** So viele Kachel-Indizes haelt der Zwischenspeicher: die Kachel unter dem Fahrzeug, die der Strecke voraus und Nachbarn. */
const val STREET_INDEX_CACHE_SIZE = 6
