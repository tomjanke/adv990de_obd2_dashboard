package de.adv990de.obd2.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashLogFormatTest {

    // 2026-12-19 10:15:30 UTC
    private val at = 1_797_675_330_000L

    private fun header(thread: String = "main") = CrashLogHeader(
        appVersion = "1.59.0", androidApi = 37, phone = "Google Pixel 8 Pro",
        atMillis = at, processAgeSeconds = 42, threadName = thread,
    )

    private fun frames(count: Int, cls: String = "de.adv990de.obd2.Foo") =
        Array(count) { StackTraceElement(cls, "m$it", "Foo.kt", 10 + it) }

    private fun error(message: String?, frames: Array<StackTraceElement>, cause: Throwable? = null): Throwable =
        IllegalStateException(message, cause).also { it.stackTrace = frames }

    @Test
    fun theReportNamesVersionApiPhoneTimeAndThread() {
        val text = formatCrashLog(header("DefaultDispatcher-worker-3"), error("boom", frames(1)))
        assertTrue(text.startsWith("OBD Dashboard crash report\n"))
        assertTrue(text, text.contains("\napp: 1.59.0\n"))
        assertTrue(text, text.contains("\nandroid: 37\n"))
        assertTrue(text, text.contains("\nphone: Google Pixel 8 Pro\n"))
        assertTrue(text, text.contains("\ntime: 2026-12-19 10:15:30 UTC\n"))
        assertTrue(text, text.contains("\nprocess age: 42 s\n"))
        assertTrue(text, text.contains("\nthread: DefaultDispatcher-worker-3\n"))
        assertTrue(text, text.contains("\n--- exception ---\njava.lang.IllegalStateException: boom\n"))
        assertTrue(text, text.contains("    at de.adv990de.obd2.Foo.m0(Foo.kt:10)\n"))
    }

    @Test
    fun theChainShowsEveryCauseWithItsFrames() {
        val root = error("root", frames(1, "r.Root"))
        val mid = error("mid", frames(1, "m.Mid"), root)
        val top = error("top", frames(1, "t.Top"), mid)
        val text = formatCrashLog(header(), top)
        val topAt = text.indexOf("IllegalStateException: top")
        val midAt = text.indexOf("Caused by: java.lang.IllegalStateException: mid")
        val rootAt = text.indexOf("Caused by: java.lang.IllegalStateException: root")
        assertTrue(text, topAt in 0 until midAt)
        assertTrue(text, midAt < rootAt)
        assertTrue(text, text.contains("at t.Top.m0(Foo.kt:10)"))
        assertTrue(text, text.contains("at m.Mid.m0(Foo.kt:10)"))
        assertTrue(text, text.contains("at r.Root.m0(Foo.kt:10)"))
    }

    @Test
    fun aLongMessageIsCutAt300Characters() {
        val text = formatCrashLog(header(), error("x".repeat(1000), frames(1)))
        val line = text.lines().first { it.startsWith("java.lang.IllegalStateException: ") }
        assertEquals("java.lang.IllegalStateException: ".length + 300 + 1, line.length) // 300 + the ellipsis
        assertTrue(line.endsWith("…"))
    }

    @Test
    fun aMessageWithLineBreaksStaysOnOneLine() {
        val text = formatCrashLog(header(), error("a\nb\r\nc", frames(1)))
        assertTrue(text, text.contains("java.lang.IllegalStateException: a b c\n"))
    }

    @Test
    fun moreThan40FramesAreCutAndSaySo() {
        val text = formatCrashLog(header(), error("big", frames(55)))
        assertEquals(40, text.lines().count { it.startsWith("    at ") })
        assertTrue(text, text.contains("    … 15 more frames\n"))
    }

    @Test
    fun exactly40FramesAreNotCut() {
        val text = formatCrashLog(header(), error("fits", frames(40)))
        assertEquals(40, text.lines().count { it.startsWith("    at ") })
        assertFalse(text, text.contains("more frames"))
    }

    @Test
    fun moreThanSixCausesAreCutAndSaySo() {
        var e: Throwable = error("c9", frames(1))
        for (i in 8 downTo 0) e = error("c$i", frames(1), e)
        val text = formatCrashLog(header(), e)
        assertEquals(1, text.lines().count { it.startsWith("java.lang.IllegalStateException: c0") })
        assertEquals(5, text.lines().count { it.startsWith("Caused by: ") })
        assertTrue(text, text.contains("… cause chain truncated"))
        assertFalse(text, text.contains("c6"))
    }

    @Test
    fun aSelfReferencingCauseDoesNotLoop() {
        val loop = object : RuntimeException("loop") {
            override val cause: Throwable get() = this
        }
        loop.stackTrace = frames(1)
        val text = formatCrashLog(header(), loop)
        assertEquals(1, text.lines().count { it.contains("RuntimeException") || it.contains("loop") })
    }

    @Test
    fun theWholeTextStaysUnder32KB() {
        var e: Throwable = error("m".repeat(500), frames(40, "a.very.long.package.name.".repeat(8) + "Cls"))
        repeat(5) { e = error("m".repeat(500), frames(40, "a.very.long.package.name.".repeat(8) + "Cls"), e) }
        val text = formatCrashLog(header(), e)
        assertTrue("size ${text.toByteArray().size}", text.toByteArray().size <= 32 * 1024)
        assertTrue(text, text.endsWith("… truncated\n"))
    }

    @Test
    fun aThrowableWithoutMessageStillHasItsClassName() {
        val text = formatCrashLog(header(), error(null, frames(1)))
        assertTrue(text, text.contains("\njava.lang.IllegalStateException\n"))
    }

    @Test
    fun aFrameWithoutFileOrLineIsStillReadable() {
        val e = error("x", arrayOf(StackTraceElement("a.B", "c", null, -2)))
        val text = formatCrashLog(header(), e)
        assertTrue(text, text.contains("    at a.B.c(Unknown Source)\n"))
    }
}
