package de.adv990de.obd2.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashLogReportTest {

    // 2026-12-19 10:15:30 UTC
    private val at = 1_797_675_330_000L
    private val stored = "OBD Dashboard crash report\napp: 1.59.0\n--- exception ---\njava.lang.IllegalStateException: boom\n    at a.B.c(B.kt:1)\n"

    @Test
    fun theTailIsAppendedWithItsHeadline() {
        val text = withAppLogTail(stored, listOf(CrashLogLine(at - 2000, "INFO", "connected"), CrashLogLine(at - 1000, "WARN", "slow")))
        assertTrue(text, text.startsWith(stored))
        assertTrue(text, text.endsWith("--- app log (last 2 lines before the crash) ---\n10:15:28 INFO connected\n10:15:29 WARN slow\n"))
    }

    @Test
    fun anEmptyTailSaysSo() {
        val text = withAppLogTail(stored, emptyList())
        assertTrue(text, text.endsWith("--- app log (no lines before the crash) ---\n"))
    }

    @Test
    fun aStoredTextWithoutATrailingNewlineStillGetsItsOwnLine() {
        val text = withAppLogTail("abc", listOf(CrashLogLine(at, "INFO", "x")))
        assertTrue(text, text.startsWith("abc\n--- app log"))
    }

    @Test
    fun theTailKeepsTheGivenOrder() {
        val lines = (1..5).map { CrashLogLine(at + it, "INFO", "m$it") }
        val text = withAppLogTail(stored, lines)
        val order = (1..5).map { text.indexOf("m$it") }
        assertEquals(order.sorted(), order)
    }

    @Test
    fun aLogMessageWithLineBreaksStaysOnOneLineAndIsCut() {
        val text = withAppLogTail(stored, listOf(CrashLogLine(at, "ERROR", "a\nb\r\nc" + "x".repeat(500))))
        val line = text.lines().first { it.contains("ERROR") }
        assertTrue(line, line.startsWith("10:15:30 ERROR a b cxxx"))
        assertEquals("10:15:30 ERROR ".length + 300 + 1, line.length)
        assertTrue(line.endsWith("…"))
    }

    @Test
    fun theHeadlineIsTheFirstLineOfTheException() {
        assertEquals("java.lang.IllegalStateException: boom", crashLogHeadline(stored))
    }

    @Test
    fun aReportWithoutAnExceptionSectionHasAFallbackHeadline() {
        assertEquals("(unreadable report)", crashLogHeadline("nothing useful"))
        assertEquals("(unreadable report)", crashLogHeadline(null))
        assertEquals("(unreadable report)", crashLogHeadline("--- exception ---\n"))
    }
}
