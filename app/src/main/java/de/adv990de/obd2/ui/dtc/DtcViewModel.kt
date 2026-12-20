package de.adv990de.obd2.ui.dtc

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.adv990de.obd2.data.DtcHistoryEntry
import de.adv990de.obd2.data.DtcHistoryRepository
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.di.ApplicationScope
import de.adv990de.obd2.R
import de.adv990de.obd2.obd.ObdErrorMapper
import de.adv990de.obd2.obd.model.ObdException
import de.adv990de.obd2.obd.model.DtcEntry
import de.adv990de.obd2.ui.UiText
import de.adv990de.obd2.ui.demoStateIn
import de.adv990de.obd2.ui.components.UndoableDeletion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DtcUiState(
    val dtcs: List<DtcEntry> = emptyList(),
    val isLoading: Boolean = false,
    /** Why the read failed. Always a visible text — a failure without one must not look like "no faults". */
    val error: UiText? = null
)

/** One row of the history view: the recorded code plus whether the vehicle reports it right now. */
data class DtcHistoryItem(val entry: DtcHistoryEntry, val isActive: Boolean)

@HiltViewModel
class DtcViewModel @Inject constructor(
    private val obdRepository: ObdRepository,
    private val dtcHistoryRepository: DtcHistoryRepository,
    @ApplicationScope appScope: CoroutineScope,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DtcUiState())

    /** The live list of the last successful read ("Aktuell"). */
    val uiState: StateFlow<DtcUiState> = _uiState

    /** Without a connection nothing can be read — the page then says "Nicht verbunden" instead of a wrong "all clear". */
    val isConnected: StateFlow<Boolean> = obdRepository.isConnectedFlow

    /** In the demo (simulated adapter) the page reads nothing and says so; checked before [isConnected]. */
    val demo: StateFlow<Boolean> = obdRepository.demoStateIn(viewModelScope)

    /**
     * The shared local-delete contract (see [UndoableDeletion]): an entry is hidden at once and deleted
     * for real after the undo window. The key is the fault code — one for the row button and the swipe,
     * all visible ones for "delete all". Runs on the app-wide scope so a delete that is still inside its
     * window survives this ViewModel (see [onCleared]). Only the LOCAL record is deleted; the vehicle's
     * fault memory is never touched (the app is read-only towards the vehicle).
     */
    private val deletion = UndoableDeletion<String>(scope = appScope) { codes ->
        dtcHistoryRepository.delete(codes)
    }

    /** Codes of the last successful live read; null until one happened, after a failed read, or without a connection. */
    private val liveCodes = MutableStateFlow<Set<String>?>(null)

    /**
     * Counts the reads. Several can overlap (the page reads on every connection change, pull-to-refresh adds one): only the
     * latest may write the live list, the state and the error — a slow OLD read finishing late must not overwrite a newer
     * answer. The same pattern as `FreezeFrameViewModel`/`VehicleInfoViewModel`.
     */
    private var generation = 0

    init {
        // A live list belongs to ONE connection. Without this, a drop and a reconnect while the page was not open left the
        // old list in place, and its codes showed "Aktiv" again with nobody having asked the vehicle on the new connection.
        viewModelScope.launch { isConnected.collect { connected -> if (!connected) liveCodes.value = null } }
    }

    /** The recorded codes the user still sees, newest first; "active" = in the last live read while connected. */
    val history: StateFlow<List<DtcHistoryItem>> =
        combine(dtcHistoryRepository.history, deletion.pending, liveCodes, isConnected) { entries, pending, live, connected ->
            entries.filter { it.code !in pending }
                .map { DtcHistoryItem(it, isActive = connected && live != null && it.code in live) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Non-null while a delete can still be taken back — drives the "Rückgängig" snackbar. */
    val undoBatchId: StateFlow<Long?> = deletion.openBatchId

    private val _undoCount = MutableStateFlow(0)

    /** How many entries the undoable batch holds — the snackbar says "1 Eintrag" or "n Einträge". */
    val undoCount: StateFlow<Int> = _undoCount.asStateFlow()

    private val _deleteAllConfirmationVisible = MutableStateFlow(false)
    val deleteAllConfirmationVisible: StateFlow<Boolean> = _deleteAllConfirmationVisible.asStateFlow()

    /**
     * Reads the fault codes (modes 03 and 07 — read-only) and records them in the local history.
     * In the demo nothing is read and nothing is recorded. Without a connection nothing is read: [ObdRepository.readDtcs] would answer an empty list, which
     * looks like "no faults" — exactly what must not be claimed while the vehicle is not even asked.
     */
    fun refresh() {
        val mine = ++generation
        viewModelScope.launch {
            // The demo is a simulation: nothing is read from the "vehicle", and nothing is recorded in the fault history — a simulated
            // "no faults" must never look like a real all-clear, a simulated code must never end up in the local record.
            if (obdRepository.isDemo) {
                _uiState.value = DtcUiState()
                liveCodes.value = null
                return@launch
            }
            if (!obdRepository.isConnectedFlow.value) {
                _uiState.value = DtcUiState()
                liveCodes.value = null
                return@launch
            }
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val dtcs = obdRepository.readDtcs()
                if (mine == generation) {
                    _uiState.value = DtcUiState(dtcs = dtcs)
                    liveCodes.value = dtcs.mapTo(HashSet()) { it.code }
                }
                // Also a superseded read is recorded: it was a real sighting, only its display is out of date.
                dtcHistoryRepository.record(dtcs)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                // NO DATA heisst hier: Das Steuergeraet hat auf die Fehlerspeicher-Abfrage nicht geantwortet. Das ist
                // KEINE Entwarnung (A9) — die Seite sagt es in diesem Zusammenhang, statt des allgemeinen Adaptertexts.
                val reason = if (e is ObdException.NoData) UiText.StringResource(R.string.dtc_no_answer) else ObdErrorMapper.toUiText(e)
                if (mine == generation) {
                    _uiState.value = DtcUiState(error = reason)
                    liveCodes.value = null
                }
            }
        }
    }

    /** Row trash button or swipe: no dialog, the snackbar offers undo. */
    fun deleteEntry(code: String) {
        _undoCount.value = 1
        deletion.schedule(setOf(code))
    }

    /** Top-bar trash: ask first — but only if there is something to delete. */
    fun requestDeleteAll() {
        if (history.value.isNotEmpty()) _deleteAllConfirmationVisible.value = true
    }

    fun cancelDeleteAll() {
        _deleteAllConfirmationVisible.value = false
    }

    /**
     * Confirmed: hide every entry the user sees now, delete exactly those after the undo window. The
     * codes are taken at this moment, so a code recorded inside the window is not swept up — it was never
     * part of what the user confirmed. ([history] already leaves out the pending ones.)
     */
    fun confirmDeleteAll() {
        _deleteAllConfirmationVisible.value = false
        val pending = deletion.pending.value
        val codes = history.value.map { it.entry.code }.filter { it !in pending }
        if (codes.isEmpty()) return
        _undoCount.value = codes.size
        deletion.schedule(codes.toSet())
    }

    fun undoDelete() = deletion.undo()

    /** The undo snackbar goes away with the screen, so an open delete becomes final right now. */
    override fun onCleared() {
        deletion.flush()
    }
}
