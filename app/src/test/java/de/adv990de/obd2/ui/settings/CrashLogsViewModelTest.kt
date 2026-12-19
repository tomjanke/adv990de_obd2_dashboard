package de.adv990de.obd2.ui.settings

import de.adv990de.obd2.crash.CrashLogHeader
import de.adv990de.obd2.crash.CrashLogStore
import de.adv990de.obd2.crash.CrashNotice
import de.adv990de.obd2.crash.formatCrashLog
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.db.entity.AppLogEntity
import de.adv990de.obd2.fakeAppPreferences
import de.adv990de.obd2.ui.components.UNDO_WINDOW_MS
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class CrashLogsViewModelTest {

    @get:Rule val tmp = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val base = 1_797_675_330_000L

    @Before fun setUp() { Dispatchers.setMain(testDispatcher) }

    @After fun tearDown() { Dispatchers.resetMain() }

    private lateinit var store: CrashLogStore
    private val seen = MutableStateFlow(0L)
    private val appLog = mockk<AppLogRepository>()
    private val prefs: AppPreferences = fakeAppPreferences().also { p ->
        every { p.crashLogLastSeenMs } returns seen
        coEvery { p.setCrashLogLastSeenMs(any()) } answers { seen.value = firstArg() }
    }

    private fun report(at: Long, message: String): String {
        val header = CrashLogHeader("1.59.0", 37, "Test Phone", at, 5, "main")
        return store.write(formatCrashLog(header, IllegalStateException(message)), at)!!
    }

    private fun vm(): CrashLogsViewModel {
        coEvery { appLog.tailBefore(any(), any(), any()) } returns emptyList()
        return CrashLogsViewModel(store, appLog, prefs, CrashNotice(), CoroutineScope(testDispatcher + Job())).also { it.ioDispatcher = testDispatcher }
    }

    private suspend fun CrashLogsViewModel.loadedRows() = rows.first { it != null }!!

    @Before fun makeStore() { store = CrashLogStore(File(tmp.root, "crash_reports")) { base } }

    @Test
    fun newerThanLastSeenIsNew() = runTest {
        report(base, "old")
        val newer = report(base + 5000, "new")
        seen.value = base + 1000
        val rows = vm().loadedRows()
        assertEquals(listOf(newer), rows.filter { it.isNew }.map { it.name })
        assertEquals(1, rows.count { !it.isNew })
    }

    @Test
    fun markAllSeenClearsTheCount() = runTest {
        report(base, "a")
        report(base + 5000, "b")
        val vm = vm()
        backgroundScope.launch { vm.unseenCount.collect {} }
        vm.loadedRows()
        assertEquals(2, vm.unseenCount.first { it == 2 })
        vm.markAllSeen()
        assertEquals(0, vm.unseenCount.first { it == 0 })
        assertEquals(base + 5000, seen.value)
    }

    @Test
    fun markAllSeenNeverMovesTheMarkerIntoTheFuture() = runTest {
        // A crash written while the phone clock was far ahead must not make every later real crash look "seen".
        report(base + 10 * 86_400_000L, "from a wrong clock")
        val vm = vm()
        vm.clock = { base + 5000 }
        vm.markAllSeen()
        testScheduler.advanceUntilIdle()
        assertEquals(base + 5000, seen.value)
    }

    @Test
    fun theLogExcerptIsLimitedToTheMinutesBeforeTheCrash() = runTest {
        val name = report(base, "boom")
        val vm = vm()
        vm.report(name)
        coVerify { appLog.tailBefore(base, base - CRASH_LOG_TAIL_WINDOW_MS, CRASH_LOG_TAIL_LINES) }
        assertEquals("ten minutes", 10 * 60_000L, CRASH_LOG_TAIL_WINDOW_MS)
    }

    @Test
    fun rowsAreNewestFirstWithTheFirstExceptionLineAsHeadline() = runTest {
        report(base, "first")
        report(base + 9000, "last")
        val rows = vm().loadedRows()
        assertEquals(listOf("java.lang.IllegalStateException: last", "java.lang.IllegalStateException: first"), rows.map { it.headline })
        assertEquals(listOf(base + 9000, base), rows.map { it.atMillis })
    }

    @Test
    fun reportReturnsNullForAnUnknownName() = runTest {
        assertNull(vm().report("crash_20261219T101530000Z.txt"))
        assertNull(vm().report("../x"))
    }

    @Test
    fun reportAppendsTheLogLinesUpToTheCrashTime() = runTest {
        val name = report(base, "boom")
        val vm = vm()
        coEvery { appLog.tailBefore(base, base - CRASH_LOG_TAIL_WINDOW_MS, 30) } returns listOf(AppLogEntity(1, base - 1000, "WARN", "link lost"))
        val text = vm.report(name)!!
        assertTrue(text, text.contains("java.lang.IllegalStateException: boom"))
        assertTrue(text, text.contains("--- app log (last 1 lines before the crash) ---"))
        assertTrue(text, text.contains("10:15:29 WARN link lost"))
        coVerify { appLog.tailBefore(base, base - CRASH_LOG_TAIL_WINDOW_MS, 30) }
    }

    @Test
    fun aFailingAppLogStillGivesTheReport() = runTest {
        val name = report(base, "boom")
        val vm = vm()
        coEvery { appLog.tailBefore(any(), any(), any()) } throws IllegalStateException("database is locked")
        val text = vm.report(name)!!
        assertTrue(text, text.contains("java.lang.IllegalStateException: boom"))
        assertTrue(text, text.contains("(no lines before the crash)"))
    }

    @Test
    fun deletedRowsDisappearAtOnceAndComeBackOnUndo() = runTest {
        val name = report(base, "a")
        report(base + 1000, "b")
        val vm = vm()
        backgroundScope.launch { vm.rows.collect {} }
        assertEquals(2, vm.loadedRows().size)

        vm.delete(name)
        assertEquals(listOf(base + 1000), vm.rows.first { it?.size == 1 }!!.map { it.atMillis })
        assertNotNull(vm.undoBatchId.value)

        vm.undo()
        assertEquals(2, vm.rows.first { it?.size == 2 }!!.size)
        assertNull(vm.undoBatchId.value)
        assertEquals(2, store.list().size)
    }

    @Test
    fun commitDeletesTheFiles() = runTest {
        val a = report(base, "a")
        val b = report(base + 1000, "b")
        val vm = vm()
        backgroundScope.launch { vm.rows.collect {} }
        vm.loadedRows()
        vm.deleteAll()
        runCurrent()
        advanceTimeBy(UNDO_WINDOW_MS + 1)
        runCurrent()
        assertTrue(store.list().isEmpty())
        assertNull(store.read(a))
        assertNull(store.read(b))
    }

    @Test
    fun aFailingStoreShowsAnEmptyListNotACrash() = runTest {
        val broken = mockk<CrashLogStore>()
        every { broken.list() } throws IllegalStateException("disk gone")
        coEvery { appLog.tailBefore(any(), any(), any()) } returns emptyList()
        val vm = CrashLogsViewModel(broken, appLog, prefs, CrashNotice(), CoroutineScope(testDispatcher + Job()))
        vm.ioDispatcher = testDispatcher
        assertEquals(emptyList<CrashLogRow>(), vm.loadedRows())
    }

    @Test
    fun theNoticeIsOfferedOnlyOncePerProcess() = runTest {
        val notice = CrashNotice()
        coEvery { appLog.tailBefore(any(), any(), any()) } returns emptyList()
        val first = CrashLogsViewModel(store, appLog, prefs, notice, CoroutineScope(testDispatcher + Job()))
        val second = CrashLogsViewModel(store, appLog, prefs, notice, CoroutineScope(testDispatcher + Job()))
        assertTrue(first.consumeNotice())
        assertFalse(first.consumeNotice())
        assertFalse(second.consumeNotice())
    }
}
