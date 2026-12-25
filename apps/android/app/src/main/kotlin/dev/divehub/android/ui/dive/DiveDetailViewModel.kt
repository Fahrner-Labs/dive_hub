package dev.divehub.android.ui.dive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.divehub.android.AppContainer
import dev.divehub.android.ui.followStoreWrites
import dev.divehub.api.models.DiveView
import dev.divehub.api.models.NeighboursView
import dev.divehub.api.models.NeighboursViewNext
import dev.divehub.api.models.NeighboursViewPrevious
import dev.divehub.api.models.RecordingSamplesView
import dev.divehub.shared.DiveHubException
import dev.divehub.shared.NoAnswerException
import dev.divehub.shared.dive.DiveRepository
import dev.divehub.shared.dive.profileRecording
import dev.divehub.shared.logbook.DiveLogbook
import dev.divehub.shared.logbook.LogbookFilter
import dev.divehub.shared.logbook.ProviderDirectory
import dev.divehub.shared.logbook.StoredDive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The profile read for a Dive's Primary recording: the samples, or why they are not drawn (FAH-421, FAH-857). */
data class ProfileRead(
    val samples: RecordingSamplesView? = null,
    val samplesPending: Boolean = false,
    val samplesError: String? = null,
)

/** An adjacent Dive read ahead for the swipe, with its profile and the store's sync time (FAH-421, FAH-857). */
data class NeighbourDive(
    val dive: DiveView,
    val syncedAt: String?,
    val profile: ProfileRead = ProfileRead(),
)

/** What the dive page draws; `error` is a code the UI translates, never the server's English text. */
data class DiveDetailUiState(
    val diveId: String? = null,
    val loading: Boolean = true,
    val dive: DiveView? = null,
    val providers: ProviderDirectory = ProviderDirectory.EMPTY,
    val neighbours: NeighboursView? = null,
    /** The previous Dive's page, read ahead so a swipe drags its content in instead of a blank page (FAH-421). */
    val previousDive: NeighbourDive? = null,
    /** The next Dive's page, read ahead so a swipe drags its content in instead of a blank page (FAH-421). */
    val nextDive: NeighbourDive? = null,
    /**
     * The new current Dive's adjacent pages are still being read after a neighbour step published it from memory;
     * a swipe onto an empty page in that window is remembered and applied when the result lands (FAH-866).
     */
    val neighboursPending: Boolean = false,
    val samples: RecordingSamplesView? = null,
    /** A stored profile that no longer decodes leaves the rest of the page standing. */
    val samplesError: String? = null,
    /** The profiles phase has not stored this Dive's series yet; the page says it is still syncing. */
    val samplesPending: Boolean = false,
    val error: String? = null,
    /** No answer at all: offline, or the instance cannot be reached (client contract §2). */
    val offline: Boolean = false,
    /** The live hint stream is delivering; the page stays quiet instead of showing "Last synced …". */
    val connected: Boolean = false,
    /** The store's last successful sync; the page's "Last synced …" line. Null before the first sync. */
    val syncedAt: String? = null,
)

/**
 * One Dive, read-only (client contract, Dives): its values with their overrides, its Recordings, the Primary
 * recording's profile, the Providers its values may come from, and the Dives on either side in the list it was opened
 * from (ADR 0042). From FAH-277 every logbook read comes from the store; the store's sync line and per-Dive profiles
 * checkpoint decide what the page says about staleness. Every query's maths lives in `shared/dive`.
 */
class DiveDetailViewModel(
    private val store: DiveLogbook,
    private val api: DiveRepository,
    private val revision: StateFlow<Long>,
    private val offlineState: StateFlow<Boolean>,
    private val connectedState: StateFlow<Boolean>,
    private val refreshDive: suspend (String) -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow(DiveDetailUiState())
    val state: StateFlow<DiveDetailUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var observing: Job? = null
    private var offlineJob: Job? = null
    private var connectedJob: Job? = null
    private var filters: Set<LogbookFilter> = emptySet()
    private var providers: ProviderDirectory? = null
    private val cachedProfiles = mutableMapOf<String, CachedProfile>()

    /** Opens a Dive with the list's settings; a previous User's page is gone already (see [forget]). */
    fun open(diveId: String, filters: Set<LogbookFilter> = this.filters) {
        this.filters = filters
        observe()
        load(diveId)
        refresh(diveId)
    }

    fun openNeighbour(diveId: String) {
        // The page the swipe dragged in already holds this Dive and its profile: publish it at once, then read the
        // new neighbours in the background, so the pager re-anchors within a frame or two (FAH-866). A neighbour
        // whose page is not the list's previous/next (a store write moved the list, or a missing page) is read first
        // as before.
        val live = _state.value
        val remembered = rememberedNeighbour(live, diveId)
        if (remembered != null) {
            publishFromMemory(live, remembered.first, remembered.second)
            load(diveId, reset = false)
            refresh(diveId)
            return
        }
        load(diveId, reset = false)
        refresh(diveId)
    }

    /** The remembered page for [diveId] only when the live list still says it is that Dive's previous or next (ADR 0042). */
    private fun rememberedNeighbour(live: DiveDetailUiState, diveId: String): Pair<NeighbourDive, Boolean>? {
        if (live.neighbours?.previous?.id == diveId && live.previousDive?.dive?.id == diveId) {
            return live.previousDive to true
        }
        if (live.neighbours?.next?.id == diveId && live.nextDive?.dive?.id == diveId) {
            return live.nextDive to false
        }
        return null
    }

    /**
     * Publishes [target] as the current Dive from its swipe page: the Dive, its stored profile and the old current as
     * the one known adjacent page, in one update. The other adjacent page is read next; the old list's pages are never
     * carried over (a stale next would be the target itself). The profile stays cached, so it is not decoded again.
     */
    private fun publishFromMemory(live: DiveDetailUiState, target: NeighbourDive, fromPrevious: Boolean) {
        val diveId = target.dive.id
        val oldCurrent = live.dive?.let { dive ->
            NeighbourDive(dive, live.syncedAt, ProfileRead(live.samples, live.samplesPending, live.samplesError))
        }
        val previousDive = if (fromPrevious) null else oldCurrent
        val nextDive = if (fromPrevious) oldCurrent else null
        val neighbours = live.neighbours?.takeIf { it.position != null }?.let { list ->
            val oldId = live.dive?.id
            NeighboursView(
                previous = if (fromPrevious) null else oldId?.let { NeighboursViewPrevious(it) },
                next = if (fromPrevious) oldId?.let { NeighboursViewNext(it) } else null,
                position = list.position!! + if (fromPrevious) -1 else 1,
                total = list.total,
            )
        }
        trimProfiles(target.dive, previousDive?.dive, nextDive?.dive)
        _state.value = live.copy(
            diveId = diveId,
            loading = false,
            dive = target.dive,
            samples = target.profile.samples,
            samplesPending = target.profile.samplesPending,
            samplesError = target.profile.samplesError,
            syncedAt = target.syncedAt,
            neighbours = neighbours,
            previousDive = previousDive,
            nextDive = nextDive,
            neighboursPending = true,
            offline = offlineState.value,
            connected = connectedState.value,
            error = null,
        )
    }

    fun retry() {
        val diveId = _state.value.diveId ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            refreshNow(diveId)
            read(diveId, reset = true)
        }
    }

    private fun refresh(diveId: String) {
        viewModelScope.launch { refreshNow(diveId) }
    }

    private suspend fun refreshNow(diveId: String) {
        try {
            refreshDive(diveId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The store stays the source; the cached page below is still worth showing.
        }
    }

    /** Forgets everything about the previous User (client contract §1 Security). */
    fun forget() {
        loadJob?.cancel()
        observing?.cancel()
        offlineJob?.cancel()
        connectedJob?.cancel()
        observing = null
        offlineJob = null
        connectedJob = null
        providers = null
        filters = emptySet()
        cachedProfiles.clear()
        _state.value = DiveDetailUiState()
    }

    private fun load(diveId: String, reset: Boolean = true) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { read(diveId, reset) }
    }

    /** A sync write rereads the same page in place; it must never put the loading state back on screen. */
    private suspend fun read(diveId: String, reset: Boolean) {
        if (reset) {
            cachedProfiles.clear()
            _state.value = DiveDetailUiState(diveId = diveId, loading = true)
        } else {
            // Keep the previous notice on screen while a background reread runs; a blank page draws nothing.
            _state.update { it.copy(diveId = diveId) }
        }
        val stored = withContext(ioDispatcher) { store.dive(diveId) }
        if (!stillOpen(diveId)) return
        if (stored == null) {
            val synced = withContext(ioDispatcher) { store.context().hasSync }
            if (!stillOpen(diveId)) return
            cachedProfiles.clear()
            _state.update {
                it.copy(
                    loading = false,
                    error = if (synced) "not_found" else null,
                    offline = !synced,
                    connected = connectedState.value,
                    dive = null,
                    neighbours = null,
                    previousDive = null,
                    nextDive = null,
                    neighboursPending = false,
                    samples = null,
                    samplesPending = false,
                    samplesError = null,
                )
            }
            return
        }
        val dive = stored.dive
        // A neighbour step must publish the Dive, its profile and the adjacent pages together: pairing the new Dive
        // with the previous list's neighbours would show (and let the user open) the wrong Dive (FAH-421).
        val swapNeighbours = !reset && _state.value.dive?.id != dive.id

        if (swapNeighbours) {
            // A neighbour step is one page swap: the Dive, its profile and the adjacent pages (chevrons included) are
            // read first and published in one update, so the chart and the arrows never describe another list
            // position (FAH-421 review, F2).
            val profile = readProfile(stored)
            if (!stillOpen(diveId)) return
            val read = readNeighbours(stored) ?: NeighboursRead()
            if (!stillOpen(diveId)) return
            _state.update {
                it.copy(
                    loading = false,
                    dive = dive,
                    samples = profile.samples,
                    samplesPending = profile.samplesPending,
                    samplesError = profile.samplesError,
                    neighbours = read.neighbours,
                    previousDive = read.previousDive,
                    nextDive = read.nextDive,
                    neighboursPending = false,
                    syncedAt = stored.syncedAt,
                    offline = offlineState.value,
                    connected = connectedState.value,
                    error = null,
                )
            }
        } else {
            // A first open publishes the page before decoding the profile, and a same-Dive sync reread keeps the page
            // and its chart up while the new one is read (FAH-421 review).
            _state.update {
                it.copy(
                    loading = false,
                    dive = dive,
                    syncedAt = stored.syncedAt,
                    offline = offlineState.value,
                    connected = connectedState.value,
                    error = null,
                )
            }
            val profile = readProfile(stored)
            if (!stillOpen(diveId)) return
            _state.update {
                it.copy(
                    samples = profile.samples,
                    samplesPending = profile.samplesPending,
                    samplesError = profile.samplesError,
                )
            }
            // The adjacent pages refresh once the list answers, without holding the page back on an API-backed filter.
            val read = readNeighbours(stored)
            if (!stillOpen(diveId)) return
            if (read != null) {
                _state.update {
                    it.copy(
                        neighbours = read.neighbours,
                        previousDive = read.previousDive,
                        nextDive = read.nextDive,
                        neighboursPending = false,
                    )
                }
            } else {
                _state.update { it.copy(neighboursPending = false) }
            }
        }
        if (!stillOpen(diveId)) return
        trimProfiles(_state.value.dive, _state.value.previousDive?.dive, _state.value.nextDive?.dive)

        val directory = providers ?: api.providers().also {
            if (it.names.isNotEmpty() || it.connected.isNotEmpty()) providers = it
        }
        if (!stillOpen(diveId)) return
        _state.update { it.copy(providers = directory) }
    }

    /** The profile for [stored]'s Primary recording, read together with the page on a neighbour step (FAH-421). */
    private suspend fun readProfile(stored: StoredDive): ProfileRead {
        val recording = profileRecording(stored.dive.recordings) ?: return ProfileRead()
        val rows = withContext(ioDispatcher) { store.seriesRows(recording.id) }
        val series = rows.map { SeriesContent(it.channel, it.offsetsMsJson, it.valuesJson) }
        if (series.isEmpty()) {
            cachedProfiles.remove(recording.id)
            return if (stored.profilePending) ProfileRead(samplesPending = true) else ProfileRead()
        }
        val cached = cachedProfiles[recording.id]
        if (cached != null && cached.series == series) return ProfileRead(samples = cached.samples)
        val samples = withContext(ioDispatcher) { store.decodeSamples(recording.id, rows) }
        if (samples != null) {
            cachedProfiles[recording.id] = CachedProfile(series, samples)
            return ProfileRead(samples = samples)
        }
        cachedProfiles.remove(recording.id)
        return if (stored.profilePending) ProfileRead(samplesPending = true) else ProfileRead(samplesError = "internal_error")
    }

    /**
     * The list around [stored]'s Dive and the adjacent pages, or null when the list cannot answer (the controls hide).
     * A neighbour the store has not synced yet has no page and is drawn as the empty end-stop until a sync stores it.
     * Each adjacent page carries its stored profile, read once for the page so a swipe draws the chart at once
     * (FAH-857). The profile cache is trimmed to this Dive and its neighbours before they are read (FAH-862).
     */
    private suspend fun readNeighbours(stored: StoredDive): NeighboursRead? = try {
        val diveId = stored.dive.id
        val neighbours = if (store.canAnswer(filters)) {
            withContext(ioDispatcher) { store.neighbours(diveId, filters) }
        } else {
            // The Push-backed filters only the API can apply (client contract, Offline reads).
            api.neighbours(diveId, filters)
        }
        val previous = neighbours.previous?.id?.let { withContext(ioDispatcher) { store.dive(it) } }
        val next = neighbours.next?.id?.let { withContext(ioDispatcher) { store.dive(it) } }
        trimProfiles(stored.dive, previous?.dive, next?.dive)
        NeighboursRead(
            neighbours = neighbours,
            previousDive = previous?.let { NeighbourDive(it.dive, it.syncedAt, readProfile(it)) },
            nextDive = next?.let { NeighbourDive(it.dive, it.syncedAt, readProfile(it)) },
        )
    } catch (_: DiveHubException) {
        null
    } catch (_: NoAnswerException) {
        null
    }

    /** Holds at most the decoded profiles of [current] and its two neighbours (FAH-862). */
    private fun trimProfiles(current: DiveView?, previous: DiveView?, next: DiveView?) {
        val keep = buildSet {
            listOfNotNull(current, previous, next).forEach { dive ->
                profileRecording(dive.recordings)?.let { add(it.id) }
            }
        }
        cachedProfiles.keys.retainAll(keep)
    }

    private data class SeriesContent(
        val channel: String,
        val offsetsMsJson: String,
        val valuesJson: String,
    )

    private data class CachedProfile(
        val series: List<SeriesContent>,
        val samples: RecordingSamplesView,
    )

    private data class NeighboursRead(
        val neighbours: NeighboursView? = null,
        val previousDive: NeighbourDive? = null,
        val nextDive: NeighbourDive? = null,
    )

    /** A different Dive (or a forgotten User) owns the state now; a read that started earlier must not write over it. */
    private fun stillOpen(diveId: String): Boolean = _state.value.diveId == diveId

    private fun observe() {
        if (observing != null) return
        observing = viewModelScope.launch {
            revision.followStoreWrites().collect {
                _state.value.diveId?.let { id ->
                    // A write during the memory-published gap invalidates the optimistic adjacent pages: the list may
                    // have moved, so drop them until the reread answers instead of showing or opening a wrong Dive.
                    _state.update {
                        if (it.neighboursPending) {
                            it.copy(neighbours = null, previousDive = null, nextDive = null)
                        } else {
                            it
                        }
                    }
                    load(id, reset = false)
                }
            }
        }
        offlineJob = viewModelScope.launch {
            offlineState.collect { offline -> _state.update { it.copy(offline = offline) } }
        }
        connectedJob = viewModelScope.launch {
            // ADR 0066: on every (re)connect, refetch what is on screen. Hints are not replayed.
            var wasConnected = connectedState.value
            connectedState.collect { connected ->
                _state.update { it.copy(connected = connected) }
                if (connected && !wasConnected) _state.value.diveId?.let { refresh(it) }
                wasConnected = connected
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DiveDetailViewModel(
                    store = container.storeLogbook,
                    api = container.dive,
                    revision = container.syncRevision,
                    offlineState = container.syncOffline,
                    connectedState = container.syncConnected,
                    refreshDive = { id -> container.refreshDiveNow(id) },
                )
            }
        }
    }
}
