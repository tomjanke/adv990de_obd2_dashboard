package de.adv990de.obd2.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CrashLogStoreTest {

    @get:Rule val tmp = TemporaryFolder()

    private val base = 1_797_675_330_000L
    private val day = 24L * 60 * 60 * 1000
    private var now = base

    private fun store(dir: File = File(tmp.root, "crash_reports")) = CrashLogStore(dir) { now }

    @Test
    fun writeThenListThenReadReturnsTheText() {
        val s = store()
        val name = s.write("hello", base)
        assertNotNull(name)
        assertTrue(isCrashLogName(name!!))
        val entries = s.list()
        assertEquals(listOf(name), entries.map { it.name })
        assertEquals(base, entries.single().atMillis)
        assertEquals(5L, entries.single().sizeBytes)
        assertEquals("hello", s.read(name))
    }

    @Test
    fun listIsNewestFirst() {
        val s = store()
        val a = s.write("a", base)!!
        val c = s.write("c", base + 2000)!!
        val b = s.write("b", base + 1000)!!
        assertEquals(listOf(c, b, a), s.list().map { it.name })
    }

    @Test
    fun theSixthWriteDropsTheOldest() {
        val s = store()
        val names = (0..5).map { s.write("r$it", base + it * 1000L)!! }
        val left = s.list().map { it.name }
        assertEquals(CrashLogStore.MAX_FILES, left.size)
        assertFalse(left.contains(names[0]))
        assertTrue(left.contains(names[5]))
    }

    @Test
    fun aTmpFileIsNeverListedAndPurgeRemovesAStaleOne() {
        val dir = File(tmp.root, "crash_reports").also { it.mkdirs() }
        val stale = File(dir, "crash_20261219T101530123Z.txt.tmp").also { it.writeText("half") }
        stale.setLastModified(now - 10 * 60_000)
        val fresh = File(dir, "crash_20261219T101531123Z.txt.tmp").also { it.writeText("half") }
        fresh.setLastModified(now)
        val s = store(dir)
        assertTrue(s.list().isEmpty())
        s.purge()
        assertFalse(stale.exists())
        assertTrue("a tmp file that may still be written is left alone", fresh.exists())
    }

    @Test
    fun namesOutsideThePatternAreIgnoredByListReadAndDelete() {
        val dir = File(tmp.root, "crash_reports").also { it.mkdirs() }
        val foreign = File(dir, "notes.txt").also { it.writeText("keep me") }
        val odd = File(dir, "crash_x.txt").also { it.writeText("odd") }
        val outside = File(tmp.root, "secret.txt").also { it.writeText("secret") }
        val s = store(dir)
        assertTrue(s.list().isEmpty())
        assertNull(s.read("notes.txt"))
        assertNull(s.read("crash_x.txt"))
        assertNull(s.read("../secret.txt"))
        assertFalse(s.delete("../secret.txt"))
        assertFalse(s.delete("notes.txt"))
        assertTrue(foreign.exists() && odd.exists() && outside.exists())
    }

    @Test
    fun purgeRemovesFilesOlderThan30Days() {
        val s = store()
        val old = s.write("old", now - 31 * day)!!
        val recent = s.write("recent", now - day)!!
        s.purge()
        assertEquals(listOf(recent), s.list().map { it.name })
        assertNull(s.read(old))
    }

    @Test
    fun anUnwritableDirectoryYieldsNullAndDoesNotThrow() {
        val notADir = File(tmp.root, "blocked").also { it.writeText("i am a file") }
        val s = store(notADir)
        assertNull(s.write("x", base))
        assertTrue(s.list().isEmpty())
    }

    @Test
    fun twoWritesInTheSameMillisecondGetDifferentNames() {
        val s = store()
        val a = s.write("a", base)!!
        val b = s.write("b", base)!!
        assertNotEquals(a, b)
        assertEquals("a", s.read(a))
        assertEquals("b", s.read(b))
    }

    @Test
    fun deleteAllLeavesForeignFiles() {
        val dir = File(tmp.root, "crash_reports").also { it.mkdirs() }
        val foreign = File(dir, "notes.txt").also { it.writeText("keep me") }
        val s = store(dir)
        s.write("a", base)
        s.write("b", base + 1)
        s.deleteAll()
        assertTrue(s.list().isEmpty())
        assertTrue(foreign.exists())
    }

    @Test
    fun deleteRemovesOnlyThatReport() {
        val s = store()
        val a = s.write("a", base)!!
        val b = s.write("b", base + 1000)!!
        assertTrue(s.delete(a))
        assertEquals(listOf(b), s.list().map { it.name })
        assertFalse(s.delete(a))
    }

    @Test
    fun aTooLongTextIsCutToTheFileLimit() {
        val s = store()
        val name = s.write("é".repeat(40_000), base)!! // 2 bytes each
        assertTrue(s.list().single().sizeBytes <= CrashLogStore.MAX_BYTES)
        assertTrue(s.read(name)!!.isNotEmpty())
    }

    @Test
    fun theNameCarriesTheTimeAndIsParsedBack() {
        val name = crashLogFileName(base)
        assertEquals("crash_20261219T101530000Z.txt", name)
        assertEquals("crash_20261219T101530000Z-2.txt", crashLogFileName(base, 2))
        assertEquals(base, crashLogTimeMillis(name))
        assertEquals(base, crashLogTimeMillis(crashLogFileName(base, 2)))
        assertNull(crashLogTimeMillis("crash_x.txt"))
    }
}
