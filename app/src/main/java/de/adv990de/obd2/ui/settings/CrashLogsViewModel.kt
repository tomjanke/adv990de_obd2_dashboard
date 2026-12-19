package de.adv990de.obd2.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.adv990de.obd2.crash.CrashLogLine
import de.adv990de.obd2.crash.CrashLogStore
import de.adv990de.obd2.crash.CrashNotice
import de.adv990de.obd2.crash.crashLogHeadline
import de.adv990de.obd2.crash.withAppLogTail
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.di.ApplicationScope
import de.adv990de.obd2.ui.components.UndoableDeletion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Eine Zeile der Liste der Absturzberichte: Dateiname (Kennung), Zeitpunkt, erste Zeile der Ausnahme und ob der Nutzer ihn noch nicht gesehen hat. */
data class CrashLogRow(val name: String, val atMillis: Long, val headline: String, val isNew: Boolean)

/** Wie viele Zeilen des App-Logs unter einem Bericht stehen. */
internal const val CRASH_LOG_TAIL_LINES = 30

/**
 * Wie weit vor dem Absturz der Auszug des App-Logs hoechstens zurueckreicht (zehn Minuten): ohne Grenze zeigte er nach einem Absturz beim Start Zeilen von vor Tagen
 * (mit Alarmwerten, Fehlercodes, Dateinamen), ohne Datum und als stuenden sie "vor dem Absturz".
 */
internal const val CRASH_LOG_TAIL_WINDOW_MS = 10 * 60_000L

@HiltViewModel
class CrashLogsViewModel @Inject constructor(
    private val store: CrashLogStore,
    private val appLog: AppLogRepository,
    private val prefs: AppPreferences,
    private val notice: CrashNotice,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {

    /** Auf diesem Dispatcher liegt jeder Zugriff auf die Dateien; Naht fuer Tests (dort der Test-Dispatcher, damit die virtuelle Zeit nicht der echten davonlaeuft). */
    internal var ioDispatcher: CoroutineDispatcher = Dispatchers.IO

    /** Die Uhr fuer [markAllSeen]; Naht fuer Tests. */
    internal var clock: () -> Long = System::currentTimeMillis

    /** Loeschen nach dem Loesch-Vertrag: sofort weg, zehn Sekunden Rueckgaengig, dann wirklich; die Dateien liegen nur lokal. */
    private val deletion = UndoableDeletion<String>(scope = appScope) { names ->
        withContext(ioDispatcher) { names.forEach { store.delete(it) } }
    }

    /** `null`, solange die Liste noch gelesen wird (die Seite zeigt dann nichts statt kurz "keine Berichte"). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val rows: StateFlow<List<CrashLogRow>?> = combine(deletion.pending, prefs.crashLogLastSeenMs) { pending, seen -> pending to seen }
        .mapLatest { (pending, seen) -> loadRows(pending, seen) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Wie viele Berichte der Nutzer noch nicht gesehen hat (der Hinweis beim Start und die Zeile in den Einstellungen). */
    val unseenCount: StateFlow<Int> = rows.map { list -> list?.count { it.isNew } ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Nicht `null`, solange ein Loeschen noch zurueckgenommen werden kann. */
    val undoBatchId: StateFlow<Long?> = deletion.openBatchId

    private suspend fun loadRows(pending: Set<String>, seen: Long): List<CrashLogRow> = withContext(ioDispatcher) {
        try {
            store.list().filter { it.name !in pending }.map { entry ->
                CrashLogRow(entry.name, entry.atMillis, crashLogHeadline(store.read(entry.name)), isNew = entry.atMillis > seen)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Der ganze Text zum Ansehen und Teilen: der gespeicherte Bericht plus der Auszug des App-Logs bis zum Absturz; `null`, wenn es ihn nicht mehr gibt. */
    suspend fun report(name: String): String? {
        val stored = withContext(ioDispatcher) { store.read(name) } ?: return null
        val atMillis = de.adv990de.obd2.crash.crashLogTimeMillis(name) ?: return stored
        val tail = try {
            appLog.tailBefore(atMillis, atMillis - CRASH_LOG_TAIL_WINDOW_MS, CRASH_LOG_TAIL_LINES).map { CrashLogLine(it.timestamp, it.level, it.message) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        return withAppLogTail(stored, tail)
    }

    /**
     * Alle vorhandenen Berichte gelten als gesehen. Auf dem App-Scope, nicht im `viewModelScope`: die Seite ruft das beim Verlassen, und der Schreibvorgang soll
     * nicht mit dem ViewModel abbrechen.
     */
    fun markAllSeen() {
        appScope.launch {
            val newest = withContext(ioDispatcher) { runCatching { store.list().maxOfOrNull { it.atMillis } }.getOrNull() } ?: return@launch
            // Nie in die Zukunft: ein Bericht, der mit falscher Uhr (vorgestellt) geschrieben wurde, liesse sonst jeden spaeteren echten Absturz als "gesehen" gelten.
            val mark = minOf(newest, clock())
            if (mark > prefs.crashLogLastSeenMs.first()) prefs.setCrashLogLastSeenMs(mark)
        }
    }

    fun delete(name: String) = deletion.schedule(setOf(name))

    fun deleteAll() {
        val names = rows.value.orEmpty().map { it.name }.toSet()
        if (names.isNotEmpty()) deletion.schedule(names)
    }

    fun undo() = deletion.undo()

    /** `true` genau einmal je Prozess: der Hinweis beim Start wird nur beim ersten Mal gezeigt. */
    fun consumeNotice(): Boolean = notice.consume()

    /** Die Snackbar geht mit der Seite, also wird das Loeschen sofort endgueltig. */
    override fun onCleared() {
        deletion.flush()
    }
}
