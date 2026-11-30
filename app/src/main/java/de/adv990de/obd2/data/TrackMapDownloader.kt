package de.adv990de.obd2.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import de.adv990de.obd2.BuildConfig
import de.adv990de.obd2.di.ApplicationScope
import de.adv990de.obd2.map.ExtractFailure
import de.adv990de.obd2.map.ExtractLimits
import de.adv990de.obd2.map.ExtractResult
import de.adv990de.obd2.map.HttpRangeSource
import de.adv990de.obd2.map.MapRefresh
import de.adv990de.obd2.map.MAP_SPACE_MARGIN_BYTES
import de.adv990de.obd2.map.PmTilesArchive
import de.adv990de.obd2.map.ProtomapsBuild
import de.adv990de.obd2.map.ProtomapsSource
import de.adv990de.obd2.map.TilePlanResult
import de.adv990de.obd2.map.TrackMapFailure
import de.adv990de.obd2.map.TrackMapState
import de.adv990de.obd2.map.TrackMapStore
import de.adv990de.obd2.map.extractTrackMap
import de.adv990de.obd2.map.mapUserAgent
import de.adv990de.obd2.map.planTrackTiles
import de.adv990de.obd2.map.removeLegacyMap
import de.adv990de.obd2.track.TrackPoint
import de.adv990de.obd2.track.TrackSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Laedt zu jedem Track seine Karte (Entwurf `<intern>/superpowers/specs/2026-11-29-track-maps-design.md`): beobachtet die Tracks, plant fuer jeden fertigen Track ohne Karte den Auszug
 * ([planTrackTiles]), laedt ihn aus dem Protomaps-Tagesbuild ([extractTrackMap]) und legt ihn im [TrackMapStore] ab. Ein Download zugleich, nur in einem nicht getakteten Netz (WLAN); geht das
 * Netz mitten im Download weg, wartet der Track wieder. **Kein Dienst, kein WorkManager:** es laeuft, solange der Prozess lebt; ein unterbrochener Download beginnt beim naechsten Start neu.
 *
 * **Im App-Log stehen nur Arten und Zahlen, nie Koordinaten, Kachelnummern oder Namen von Tracks.**
 */
@Singleton
class TrackMapDownloader internal constructor(
    private val scope: CoroutineScope,
    private val tracks: Flow<List<TrackSummary>>,
    private val store: TrackMapStore,
    private val loadPoints: suspend (Long) -> List<TrackPoint>,
    private val latestBuild: suspend () -> ProtomapsBuild,
    private val openRemote: suspend (url: String) -> PmTilesArchive?,
    private val unmetered: StateFlow<Boolean>,
    private val enabled: Flow<Boolean>,
    private val log: suspend (LogLevel, String) -> Unit,
    private val legacyDir: File?,
    private val extract: suspend (PmTilesArchive, TilePlanResult.Plan, File, ExtractLimits, (Int, Int) -> Unit) -> ExtractResult =
        { source, plan, target, limits, progress -> extractTrackMap(source, plan, target, limits, progress) },
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
        trackRepository: TrackRepository,
        appLog: AppLogRepository,
        appPreferences: AppPreferences,
    ) : this(
        scope = scope,
        tracks = trackRepository.tracks,
        store = TrackMapStore(File(context.filesDir, "maps")),
        loadPoints = { trackRepository.points(it) },
        latestBuild = ProtomapsSource(mapUserAgent(BuildConfig.VERSION_NAME)).let { source -> { source.latest() } },
        openRemote = { url -> PmTilesArchive.open(HttpRangeSource(url, mapUserAgent(BuildConfig.VERSION_NAME))) },
        unmetered = UnmeteredNetwork(context).state(scope),
        enabled = appPreferences.trackMapsEnabled,
        log = { level, message -> appLog.log(level, message) },
        legacyDir = File(context.filesDir, "map"),
    )

    private val _states = MutableStateFlow<Map<Long, TrackMapState>>(emptyMap())

    /** Der Zustand der Karte je Track; ein Track ohne Eintrag hat [TrackMapState.None]. */
    val states: StateFlow<Map<Long, TrackMapState>> = _states.asStateFlow()

    private val queueLock = Mutex()
    private val queue = ArrayDeque<Long>()
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private var known: Set<Long> = emptySet()
    private var currentId: Long? = null
    private var currentJob: Job? = null
    private var lostNetwork = false

    /** Der zuletzt gesehene Stand des Schalters „Karten laden“ (vor dem ersten Lesen gilt „aus“, wie der Standard). Wird unter [queueLock] geschrieben. */
    @Volatile private var automatic = false

    /** Tracks, deren Karte der Nutzer selbst angestossen hat (Karte laden, Aktualisieren, neuer Versuch): das Ausschalten des Schalters laesst sie in Ruhe. Nur unter [queueLock]. */
    private val manual = HashSet<Long>()
    private var started = false

    /** Beginnt zu beobachten und zu laden. Mehrfaches Rufen tut nichts. */
    fun start() {
        if (started) return
        started = true
        scope.launch { observeTracks() }
        scope.launch { observeNetwork() }
        scope.launch { work() }
    }

    /** Der Leser der Karte des Tracks fuer den Zeichner oder `null`. */
    suspend fun archive(trackId: Long): PmTilesArchive? = store.archive(trackId)

    /** Plant einen neuen Versuch fuer einen Track ohne Karte (zum Beispiel nach einem Fehler). */
    fun retry(trackId: Long) {
        scope.launch { enqueue(trackId, byUser = true) }
    }

    /**
     * Laedt die Karte des Tracks neu (Aktualisieren, nur im WLAN, auf Tipp des Nutzers): bei vorhandener Karte bleibt sie in Gebrauch und wird erst durch die fertige, geprueft neue ersetzt; ein Fehler
     * laesst sie unveraendert ([MapRefresh.Failed]). Ist die Karte gescheitert, ist es ein neuer Versuch wie [retry]. Laeuft oder wartet sie schon, tut es nichts. Die Quelle ist der neueste
     * Protomaps-Stand; ist es derselbe wie beim letzten Laden, kommt dieselbe Karte noch einmal.
     */
    fun update(trackId: Long) {
        scope.launch { enqueueUpdate(trackId) }
    }

    // ── Beobachten ──────────────────────────────────────────────────────────────────────────────────────────

    private suspend fun observeTracks() {
        var first = true
        // `combine` wartet auf beide ersten Werte: vor dem Lesen des Schalters wird nie ein Track eingeplant.
        combine(
            tracks.map { list -> list.filter { !it.running && it.pointCount > 0 }.map { it.id }.toSet() to list.map { it.id }.toSet() }.distinctUntilChanged(),
            enabled.distinctUntilChanged(),
        ) { ids, on -> Triple(ids.first, ids.second, on) }
            .collect { (eligible, all, on) ->
                if (first) {
                    first = false
                    startUp(all)
                }
                // Gelöschte Tracks: Warteschlange, laufender Download, Datei, Zustand.
                for (gone in known - all) removeTrack(gone)
                known = all
                applySwitch(on, eligible)
            }
    }

    /**
     * Der Schalter „Karten laden“: an plant jeden Track ohne Karte ein; aus plant nichts mehr ein, nimmt beim Wechsel die selbst eingeplanten Downloads zurueck (Schlange und laufender Download,
     * die vom Nutzer angestossenen bleiben) und meldet die Tracks ohne Karte als [TrackMapState.Disabled]. Vorhandene Karten bleiben immer.
     */
    private suspend fun applySwitch(on: Boolean, eligible: Set<Long>) {
        var cancelCurrent = false
        val wasOn = queueLock.withLock {
            val before = automatic
            automatic = on
            if (!on && before) {
                queue.removeAll { it !in manual }
                currentId?.let { if (it !in manual) cancelCurrent = true }
            }
            before
        }
        if (on) {
            for (id in eligible) {
                val state = _states.value[id]
                if (state == null || state == TrackMapState.Disabled) enqueue(id)
            }
            return
        }
        val kept = queueLock.withLock { manual.toSet() }
        _states.update { map ->
            var next = map
            for (id in eligible) {
                val state = next[id]
                val switchedOff = wasOn && id !in kept && (state is TrackMapState.Waiting || state is TrackMapState.Downloading || state is TrackMapState.Failed)
                if (state == null || switchedOff) next = next + (id to TrackMapState.Disabled)
            }
            next
        }
        if (cancelCurrent) currentJob?.cancel()
    }

    /** Beim ersten Stand der Tracks: alte Einzel-Karte der Einstellung und verwaiste Dateien weg, vorhandene Karten als fertig melden. */
    private suspend fun startUp(allIds: Set<Long>) {
        legacyDir?.let { removeLegacyMap(it) }
        store.prepare()
        store.cleanUp(allIds)
        val ready = HashMap<Long, TrackMapState>()
        for (id in store.mapIds()) {
            val info = store.inspect(id) ?: continue
            ready[id] = TrackMapState.Ready(info)
        }
        _states.update { it + ready }
    }

    private suspend fun observeNetwork() {
        var previous = unmetered.value
        unmetered.collect { now ->
            // Ein Netz kommt: gescheiterte Versuche, die am Netz lagen, noch einmal.
            if (now && !previous && automatic) {
                for ((id, state) in _states.value) {
                    if (state is TrackMapState.Failed && state.reason == TrackMapFailure.SOURCE_UNREACHABLE) enqueue(id)
                }
            }
            previous = now
        }
    }

    private suspend fun removeTrack(id: Long) {
        queueLock.withLock {
            queue.remove(id)
            manual.remove(id)
        }
        if (currentId == id) currentJob?.cancelAndJoin()
        store.delete(id)
        _states.update { it - id }
    }

    private suspend fun enqueueUpdate(id: Long) {
        when (val state = _states.value[id]) {
            is TrackMapState.Failed, is TrackMapState.Disabled -> enqueue(id, byUser = true)
            is TrackMapState.Ready -> {
                val added = queueLock.withLock {
                    // Zustand und Schlange im selben Zug: ein zweites `update` sieht entweder das alte Bild (und wartet auf den Lock) oder schon „wartet“.
                    val current = _states.value[id] as? TrackMapState.Ready
                    val idle = current != null && (current.refresh is MapRefresh.None || current.refresh is MapRefresh.Failed)
                    if (idle && id !in queue && id != currentId) {
                        queue.addLast(id)
                        manual += id
                        _states.update { map -> (map[id] as? TrackMapState.Ready)?.let { map + (id to it.copy(refresh = MapRefresh.Waiting)) } ?: map }
                        true
                    } else false
                }
                if (added) wake.trySend(Unit)
            }
            else -> Unit
        }
    }

    /** [byUser]: der Nutzer hat es angestossen; so ein Download ueberlebt das Ausschalten des Schalters. */
    private suspend fun enqueue(id: Long, byUser: Boolean = false) {
        val added = queueLock.withLock {
            val state = _states.value[id]
            if (state is TrackMapState.Ready || state is TrackMapState.Downloading || id in queue || id == currentId) false
            else {
                queue.addLast(id)
                if (byUser) manual += id
                true
            }
        }
        if (added) {
            _states.update { it + (id to TrackMapState.Waiting) }
            wake.trySend(Unit)
        }
    }

    // ── Laden ───────────────────────────────────────────────────────────────────────────────────────────────

    private suspend fun work() {
        while (true) {
            // `currentId` wird im selben Zug gesetzt wie die Entnahme: ein gleichzeitiges `update`/`retry` sieht den Track immer entweder in der Schlange oder als laufend.
            val id = queueLock.withLock { queue.removeFirstOrNull()?.also { currentId = it } }
            if (id == null) {
                wake.receive()
                continue
            }
            if (!unmetered.value) {
                // Alle wartenden (auch dieser) bleiben Waiting, bis ein WLAN da ist.
                queueLock.withLock {
                    currentId = null
                    queue.addFirst(id)
                }
                unmetered.first { it }
                continue
            }
            runDownload(id)
        }
    }

    private suspend fun runDownload(id: Long) {
        lostNetwork = false
        currentId = id
        val job = scope.launch { download(id) }
        currentJob = job
        // Der Schalter ging aus, bevor der Job stand (`applySwitch` fand ihn noch nicht): ein selbst eingeplanter Download endet hier.
        if (!automatic && queueLock.withLock { id !in manual }) job.cancel()
        val watcher = scope.launch {
            unmetered.first { !it }
            lostNetwork = true
            job.cancel()
        }
        job.join()
        watcher.cancel()
        currentJob = null
        currentId = null
        if (job.isCancelled && lostNetwork && id in known) {
            // Das Netz ging weg: der Track wartet wieder, vorn in der Schlange.
            queueLock.withLock { queue.addFirst(id) }
            _states.update { map -> map + (id to (map[id].let { current -> if (current is TrackMapState.Ready) current.copy(refresh = MapRefresh.Waiting) else TrackMapState.Waiting })) }
        } else {
            val byUser = queueLock.withLock { manual.remove(id) }
            if (job.isCancelled) {
                // Der Track wurde geloescht (`removeTrack` raeumt dann auf) oder der Schalter ging aus: ohne Karte heisst das „aus“.
                store.tempFile(id).delete()
                if (!automatic && !byUser && id in known && _states.value[id].let { it == null || it is TrackMapState.Downloading || it is TrackMapState.Waiting }) set(id, TrackMapState.Disabled)
            }
        }
    }

    private suspend fun download(id: Long) {
        // Eine vorhandene Karte (Aktualisieren) bleibt in Gebrauch: nur ihr `refresh` zeigt den Fortschritt.
        val base = _states.value[id] as? TrackMapState.Ready
        fun progress(done: Int, total: Int) = set(id, base?.copy(refresh = MapRefresh.Running(done, total)) ?: TrackMapState.Downloading(done, total))
        progress(0, 0)
        val points = loadPoints(id)
        val plan = when (val p = planTrackTiles(points)) {
            is TilePlanResult.NoPoints -> return fail(id, TrackMapFailure.NO_POINTS, base)
            is TilePlanResult.TooLarge -> return fail(id, TrackMapFailure.TOO_LARGE, base)
            is TilePlanResult.Plan -> p
        }
        val build = when (val b = latestBuild()) {
            is ProtomapsBuild.Found -> b
            is ProtomapsBuild.Incompatible -> return fail(id, TrackMapFailure.SOURCE_INCOMPATIBLE, base)
            is ProtomapsBuild.Unreachable -> return fail(id, TrackMapFailure.SOURCE_UNREACHABLE, base)
        }
        val remote = openRemote(build.url) ?: return fail(id, TrackMapFailure.SOURCE_UNREACHABLE, base)
        if (!remote.supported) return fail(id, TrackMapFailure.SOURCE_INCOMPATIBLE, base)
        if (!store.prepare()) return fail(id, TrackMapFailure.WRITE_FAILED, base)
        val free = store.freeBytes() - MAP_SPACE_MARGIN_BYTES
        val limits = ExtractLimits(maxBytes = minOf(ExtractLimits().maxBytes, free.coerceAtLeast(0)))
        log(LogLevel.INFO, "Track map ${if (base != null) "update" else "download"} started (${plan.tiles.size} tiles planned)")
        val target = store.tempFile(id)
        val result = try {
            extract(remote, plan, target, limits) { done, total -> progress(done, total) }
        } catch (e: CancellationException) {
            target.delete()
            throw e
        }
        when (result) {
            is ExtractResult.Done -> {
                val info = store.commit(id)
                if (info == null) {
                    fail(id, TrackMapFailure.WRITE_FAILED, base)
                } else {
                    set(id, TrackMapState.Ready(info, MapRefresh.None, (base?.revision ?: 0) + 1))
                    log(LogLevel.INFO, "Track map ready (${result.tiles} tiles, ${result.bytes / 1_000_000} MB, ${result.missing} missing)")
                }
            }
            is ExtractResult.TooLarge ->
                fail(id, if (result.bytes > ExtractLimits().maxBytes) TrackMapFailure.TOO_LARGE else TrackMapFailure.NO_SPACE, base)
            is ExtractResult.Failed -> fail(
                id,
                when (result.reason) {
                    ExtractFailure.UNSUPPORTED_SOURCE -> TrackMapFailure.SOURCE_INCOMPATIBLE
                    ExtractFailure.NO_TILES, ExtractFailure.SOURCE_UNREADABLE -> TrackMapFailure.SOURCE_UNREACHABLE
                    ExtractFailure.WRITE_FAILED -> TrackMapFailure.WRITE_FAILED
                },
                base,
            )
        }
    }

    private fun set(id: Long, state: TrackMapState) {
        _states.update { it + (id to state) }
    }

    /** Ein Fehler: ohne Karte ist der Track gescheitert, mit Karte ([base], Aktualisieren) bleibt sie unveraendert da und nur das Aktualisieren ist gescheitert. */
    private suspend fun fail(id: Long, reason: TrackMapFailure, base: TrackMapState.Ready? = null) {
        if (base != null) {
            set(id, base.copy(refresh = MapRefresh.Failed(reason)))
            log(LogLevel.WARN, "Track map update failed: $reason")
        } else {
            set(id, TrackMapState.Failed(reason))
            log(LogLevel.WARN, "Track map download failed: $reason")
        }
    }
}
