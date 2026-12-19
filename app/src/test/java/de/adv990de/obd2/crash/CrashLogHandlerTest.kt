package de.adv990de.obd2.crash

import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class CrashLogHandlerTest {

    @get:Rule val tmp = TemporaryFolder()

    private val base = 1_797_675_330_000L
    private val crash = IllegalStateException("boom")
    private val calls = mutableListOf<String>()

    private fun store(dir: File = File(tmp.root, "crash_reports")) = CrashLogStore(dir) { base }

    private fun header(t: Thread) = CrashLogHeader("1.59.0", 37, "Test Phone", base, 7, t.name)

    private val previous = Thread.UncaughtExceptionHandler { _, e -> calls += "previous:${e.message}" }

    @Test
    fun itWritesAReportAndThenCallsThePreviousHandler() {
        val store = store()
        val handler = CrashLogHandler(
            Thread.UncaughtExceptionHandler { _, e ->
                calls += "previous:${e.message}:reports=${store.list().size}"
            },
            store, ::header,
        )
        handler.uncaughtException(Thread.currentThread(), crash)
        assertEquals(listOf("previous:boom:reports=1"), calls) // written before the previous handler runs
        assertTrue(store.read(store.list().single().name)!!.contains("java.lang.IllegalStateException: boom"))
    }

    @Test
    fun itCallsThePreviousHandlerWhenWritingFails() {
        val blocked = File(tmp.root, "blocked").also { it.writeText("a file, not a folder") }
        CrashLogHandler(previous, store(blocked), ::header).uncaughtException(Thread.currentThread(), crash)
        assertEquals(listOf("previous:boom"), calls)
    }

    @Test
    fun itCallsThePreviousHandlerWhenTheHeaderLambdaThrows() {
        CrashLogHandler(previous, store()) { throw IllegalArgumentException("no header") }
            .uncaughtException(Thread.currentThread(), crash)
        assertEquals(listOf("previous:boom"), calls)
    }

    @Test
    fun anOutOfMemoryErrorInTheWriterDoesNotReplaceTheOriginalCrash() {
        val failing = mockk<CrashLogStore>()
        every { failing.write(any(), any()) } throws OutOfMemoryError("no memory")
        val seen = mutableListOf<Throwable>()
        CrashLogHandler(Thread.UncaughtExceptionHandler { _, e -> seen += e }, failing, ::header)
            .uncaughtException(Thread.currentThread(), crash)
        assertEquals(1, seen.size)
        assertSame(crash, seen.single())
    }

    @Test
    fun aSecondCrashWhileHandlingOnlyCallsThePreviousHandler() {
        val store = store()
        lateinit var handler: CrashLogHandler
        val second = RuntimeException("second")
        handler = CrashLogHandler(previous, store) { t ->
            handler.uncaughtException(t, second) // a crash inside the handler itself
            header(t)
        }
        handler.uncaughtException(Thread.currentThread(), crash)
        assertEquals(listOf("previous:second", "previous:boom"), calls)
        assertEquals(1, store.list().size)
    }

    @Test
    fun aCrashOnAnotherThreadWhileHandlingIsNotWrittenAndStillReachesThePreviousHandler() {
        val store = store()
        val inside = CountDownLatch(1)
        val release = CountDownLatch(1)
        val previousCalls = AtomicInteger()
        val handler = CrashLogHandler(Thread.UncaughtExceptionHandler { _, _ -> previousCalls.incrementAndGet() }, store) { t ->
            inside.countDown()
            release.await(5, TimeUnit.SECONDS)
            header(t)
        }
        val first = Thread { handler.uncaughtException(Thread.currentThread(), crash) }.also { it.start() }
        assertTrue(inside.await(5, TimeUnit.SECONDS))
        val other = Thread { handler.uncaughtException(Thread.currentThread(), RuntimeException("other")) }
        other.start()
        other.join(5000)
        assertEquals(1, previousCalls.get()) // the other thread's crash passed straight through
        release.countDown()
        first.join(5000)
        assertEquals(2, previousCalls.get())
        assertEquals(1, store.list().size)
    }

    @Test
    fun itWorksWithoutAPreviousHandler() {
        CrashLogHandler(null, store(), ::header).uncaughtException(Thread.currentThread(), crash)
        assertEquals(1, store().list().size)
    }

    @Test
    fun theReportContainsTheThreadName() {
        val store = store()
        val t = Thread({}, "worker-42")
        CrashLogHandler(previous, store, ::header).uncaughtException(t, crash)
        assertTrue(store.read(store.list().single().name)!!.contains("\nthread: worker-42\n"))
    }

    @Test
    fun theHandlerCanBeUsedForTwoCrashesInARow() {
        val store = store()
        val handler = CrashLogHandler(previous, store, ::header)
        handler.uncaughtException(Thread.currentThread(), crash)
        handler.uncaughtException(Thread.currentThread(), RuntimeException("again"))
        assertEquals(2, store.list().size)
    }
}
