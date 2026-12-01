package de.adv990de.obd2.map

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StreetIndexCacheTest {
    private val a = TileKey(15, 1, 1)
    private val b = TileKey(15, 2, 1)

    @Test fun theSameTileIsLoadedOnceAndServedFromMemory() = runTest {
        var loads = 0
        val index = RoadIndex(4096, emptyList())
        val cache = StreetIndexCache(this) { loads++; index }
        assertSame(index, cache.get(a))
        assertSame(index, cache.get(a))
        assertEquals(1, loads)
    }

    @Test fun twoAskersAtTheSameTimeShareOneLoad() = runTest {
        var loads = 0
        val gate = CompletableDeferred<RoadIndex?>()
        val cache = StreetIndexCache(this) { loads++; gate.await() }
        val first = async { cache.get(a) }
        val second = async { cache.get(a) }
        advanceUntilIdle()
        val index = RoadIndex(4096, emptyList())
        gate.complete(index)
        assertSame(index, first.await())
        assertSame(index, second.await())
        assertEquals(1, loads)
    }

    @Test fun aMissingTileIsRememberedAsEmptyAndNotLoadedAgain() = runTest {
        var loads = 0
        val cache = StreetIndexCache(this) { loads++; null }
        assertNull(cache.get(a))
        assertNull(cache.get(a))
        assertEquals(1, loads)
    }

    @Test fun aFailingLoaderCountsAsEmptyToo() = runTest {
        var loads = 0
        val cache = StreetIndexCache(this) { loads++; error("kaputt") }
        assertNull(cache.get(a))
        assertNull(cache.get(a))
        assertEquals(1, loads)
    }

    @Test fun theOldestTileIsEvictedWhenTheCapacityIsExceeded() = runTest {
        val loads = HashMap<TileKey, Int>()
        val cache = StreetIndexCache(this, capacity = 2) { loads.merge(it, 1, Int::plus); RoadIndex(4096, emptyList()) }
        val c = TileKey(15, 3, 1)
        cache.get(a); cache.get(b)
        cache.get(a) // a ist wieder die juengste, b die aelteste
        cache.get(c) // verdraengt b
        cache.get(a); cache.get(c)
        assertEquals(1, loads[a]); assertEquals(1, loads[c])
        cache.get(b)
        assertEquals(2, loads[b])
    }

    @Test fun cancellingAnAskerDoesNotCancelTheSharedLoad() = runTest {
        val gate = CompletableDeferred<RoadIndex?>()
        var loads = 0
        val cache = StreetIndexCache(this) { loads++; gate.await() }
        val first = async { cache.get(a) }
        advanceUntilIdle()
        first.cancelAndJoin()
        val second = async { cache.get(a) }
        advanceUntilIdle()
        val index = RoadIndex(4096, emptyList())
        gate.complete(index)
        assertSame(index, second.await())
        assertEquals(1, loads)
    }
}
