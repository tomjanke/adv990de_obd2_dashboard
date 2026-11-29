package de.adv990de.obd2.map

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream

class PmTilesWriterTest {

    private class Built(val bytes: ByteArray, val archive: PmTilesArchive)

    private fun gz(text: String) = PmTilesTestWriter.gzip(text.toByteArray())

    /** Schreibt [tiles] (Kennung → gepackte Bytes, steigende Kennung) mit dem Schreiber und liefert die Datei samt Leser. */
    private fun build(
        tiles: List<Pair<Long, ByteArray>>,
        sameDataAsPrevious: Set<Long> = emptySet(),
        metadata: String = """{"attribution":"test"}""",
        minZoom: Int = 0,
        maxZoom: Int = 3,
    ): Built {
        val data = ByteArrayOutputStream()
        val entries = ArrayList<PmEntry>()
        var prev: PmEntry? = null
        for ((id, bytes) in tiles) {
            val e = if (id in sameDataAsPrevious && prev != null) PmEntry(id, prev.offset, prev.length, 1)
            else PmEntry(id, data.size().toLong(), bytes.size.toLong(), 1).also { data.write(bytes) }
            entries += e
            prev = e
        }
        val prefix = buildPmTilesPrefix(entries, data.size().toLong(), metadata, minZoom, maxZoom, 9.0, 49.0, 11.0, 51.0)
        val all = prefix + data.toByteArray()
        return Built(all, runBlocking { PmTilesArchive.open(ByteArraySource(all))!! })
    }

    private fun tilesOf(z: Int) = (0 until (1 shl z)).flatMap { x -> (0 until (1 shl z)).map { y -> TileKey(z, x, y) } }
        .map { tileId(it)!! to it }.sortedBy { it.first }

    @Test
    fun `every tile written comes back byte for byte`() {
        val keys = tilesOf(2) + tilesOf(3)
        val tiles = keys.map { (id, k) -> id to gz("tile ${k.z}/${k.x}/${k.y}") }
        val built = build(tiles)
        assertTrue(built.archive.supported)
        for ((id, k) in keys) {
            val expected = "tile ${k.z}/${k.x}/${k.y}".toByteArray()
            assertArrayEquals("tile $k (id $id)", expected, runBlocking { built.archive.tile(k) })
        }
        assertNull(runBlocking { built.archive.tile(TileKey(3, 0, 0).copy(z = 1, x = 0, y = 0)) })
    }

    @Test
    fun `a tile that was not written is not found and entry gives place and length`() {
        val a = tileId(TileKey(3, 1, 1))!!
        val b = tileId(TileKey(3, 5, 6))!!
        val first = gz("first")
        val second = gz("second payload")
        val built = build(listOf(a to first, b to second).sortedBy { it.first })
        assertNull(runBlocking { built.archive.entry(TileKey(3, 2, 2)) })
        val ea = runBlocking { built.archive.entry(TileKey(3, 1, 1)) }!!
        val eb = runBlocking { built.archive.entry(TileKey(3, 5, 6)) }!!
        assertEquals(first.size.toLong(), ea.length)
        assertEquals(second.size.toLong(), eb.length)
        assertTrue(ea.offset != eb.offset)
    }

    @Test
    fun `consecutive tiles with the same data become one run and every tile of it is found`() {
        val ids = (10L..14L).toList()
        val shared = gz("ocean")
        val tiles = ids.map { it to shared }
        val built = build(tiles, sameDataAsPrevious = ids.drop(1).toSet(), minZoom = 1, maxZoom = 2)
        // Kopf: 5 adressierte Kacheln, 1 Eintrag, 1 Inhalt.
        fun u64(at: Int) = (0 until 8).fold(0L) { acc, i -> acc or ((built.bytes[at + i].toLong() and 0xFF) shl (8 * i)) }
        assertEquals(5L, u64(72))
        assertEquals(1L, u64(80))
        assertEquals(1L, u64(88))
        // Stufe 2 beginnt bei Kennung 5; 10..14 sind Kachelkennungen der Stufe 2.
        val keys = tilesOf(2).filter { it.first in 10L..14L }.map { it.second }
        assertEquals(5, keys.size)
        for (k in keys) assertArrayEquals("tile $k", "ocean".toByteArray(), runBlocking { built.archive.tile(k) })
    }

    @Test
    fun `the same data in separated tiles stay two entries`() {
        val shared = gz("ocean")
        val tiles = listOf(10L to shared, 12L to shared)
        val built = build(tiles, sameDataAsPrevious = setOf(12L), minZoom = 2, maxZoom = 2)
        fun u64(at: Int) = (0 until 8).fold(0L) { acc, i -> acc or ((built.bytes[at + i].toLong() and 0xFF) shl (8 * i)) }
        assertEquals(2L, u64(72))
        assertEquals(2L, u64(80)) // keine Lauflaenge: Kennung 11 fehlt dazwischen
        assertEquals(1L, u64(88))
    }

    @Test
    fun `with many tiles the writer uses leaf directories and the root fits in the first 16 KiB`() {
        // 20 000 Eintraege mit unregelmaessigen Kennungen und Laengen (damit gzip sie nicht auf nichts zusammendrueckt); die Kacheldaten sind Fuellbytes: nur die Verzeichnisse zaehlen.
        val random = java.util.Random(42)
        var id = 1_000_000L
        var offset = 0L
        val entries = (0 until 20_000).map {
            id += 1 + random.nextInt(500)
            val length = 100L + random.nextInt(60_000)
            PmEntry(id, offset, length, 1).also { offset += length + random.nextInt(3) }
        }
        val prefix = buildPmTilesPrefix(entries, offset, "{}", 0, 15, 9.0, 49.0, 11.0, 51.0)
        val archive = runBlocking { PmTilesArchive.open(ByteArraySource(prefix + ByteArray(0))) }!!
        assertTrue("leaf directories expected", archive.header.leafDirsLength > 0)
        assertTrue("root + header must fit 16 KiB, was ${archive.header.rootDirOffset + archive.header.rootDirLength}", archive.header.rootDirOffset + archive.header.rootDirLength <= 16_384)
        for (k in listOf(0, 1, 4_095, 4_096, 9_999, 19_999)) {
            val e = runBlocking { archive.entry(keyOf(entries[k].tileId)) }
            assertNotNull("entry $k", e)
            assertEquals(entries[k].offset, e!!.offset)
            assertEquals(entries[k].length, e.length)
        }
        assertNull(runBlocking { archive.entry(keyOf(entries[0].tileId - 1)) })
    }

    @Test
    fun `header zoom range bounds and flags are written`() {
        val built = build(listOf(tileId(TileKey(1, 0, 0))!! to gz("x")), minZoom = 1, maxZoom = 1)
        val h = built.archive.header
        assertEquals(1, h.minZoom)
        assertEquals(1, h.maxZoom)
        assertEquals(9.0, h.minLon, 1e-7)
        assertEquals(49.0, h.minLat, 1e-7)
        assertEquals(11.0, h.maxLon, 1e-7)
        assertEquals(51.0, h.maxLat, 1e-7)
        assertEquals(PmCompression.GZIP, h.internalCompression)
        assertEquals(PmCompression.GZIP, h.tileCompression)
        assertEquals(PmTileType.MVT, h.tileType)
        assertEquals(1, built.bytes[96].toInt()) // clustered
        assertEquals(127L, h.rootDirOffset)
        assertEquals(built.bytes.size.toLong(), h.tileDataOffset + h.tileDataLength)
    }

    @Test
    fun `the metadata is stored as given`() {
        val json = """{"attribution":"© OpenStreetMap","name":"x"}"""
        val built = build(listOf(tileId(TileKey(0, 0, 0))!! to gz("x")), metadata = json, minZoom = 0, maxZoom = 0)
        assertEquals(json, runBlocking { built.archive.metadataJson() })
    }

    @Test
    fun `wrong input is refused`() {
        fun refuses(entries: List<PmEntry>, dataLength: Long = 100, minZoom: Int = 0, maxZoom: Int = 5) {
            try {
                buildPmTilesPrefix(entries, dataLength, "{}", minZoom, maxZoom, 0.0, 0.0, 1.0, 1.0)
                fail("expected IllegalArgumentException for $entries")
            } catch (_: IllegalArgumentException) {
            }
        }
        refuses(emptyList())
        refuses(listOf(PmEntry(5, 0, 10, 1), PmEntry(5, 10, 10, 1))) // gleiche Kennung
        refuses(listOf(PmEntry(6, 0, 10, 1), PmEntry(5, 10, 10, 1))) // fallend
        refuses(listOf(PmEntry(5, 95, 10, 1))) // ueber das Ende der Daten
        refuses(listOf(PmEntry(5, 0, 0, 1))) // leere Kachel
        refuses(listOf(PmEntry(5, 0, 10, 2))) // Lauflaenge vom Aufrufer
        refuses(listOf(PmEntry(5, 0, 10, 1)), minZoom = 3, maxZoom = 2)
    }

    /** Die Kachel zu einer Kennung (Umkehrung von [tileId], Hilbert-Kurve d → (x, y)); prueft den Rueckweg. */
    private fun keyOf(id: Long): TileKey {
        var z = 0
        var base = 0L
        while (id >= base + (1L shl (2 * z))) {
            base += 1L shl (2 * z)
            z++
        }
        var t = id - base
        var x = 0L
        var y = 0L
        var s = 1L
        while (s < (1L shl z)) {
            val rx = 1L and (t / 2)
            val ry = 1L and (t xor rx)
            if (ry == 0L) {
                if (rx == 1L) {
                    x = s - 1 - x
                    y = s - 1 - y
                }
                val tmp = x
                x = y
                y = tmp
            }
            x += s * rx
            y += s * ry
            t /= 4
            s *= 2
        }
        val key = TileKey(z, x.toInt(), y.toInt())
        check(tileId(key) == id) { "inverse failed for $id" }
        return key
    }
}
