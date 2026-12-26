package dev.divehub.android.ui.places

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.divehub.android.AppContainer
import dev.divehub.shared.places.PlaceCentre
import dev.divehub.shared.places.PlaceSite
import dev.divehub.shared.places.PlacesRead
import dev.divehub.shared.places.PlacesSnapshot
import dev.divehub.shared.places.StorePlaces
import dev.divehub.shared.sync.SyncProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Places list's two segments (A-20). */
enum class PlacesSegment { Sites, Centres }

/**
 * What the Places screen draws. [syncedAt], [offline], [never], [error], [loading] and the syncing line describe the
 * selected [segment]'s cached list; both lists come from the shared read store.
 */
data class PlacesUiState(
    val loading: Boolean = true,
    val sites: List<PlaceSite> = emptyList(),
    val centres: List<PlaceCentre> = emptyList(),
    val syncedAt: String? = null,
    val offline: Boolean = false,
    val never: Boolean = false,
    val error: Boolean = false,
    val segment: PlacesSegment = PlacesSegment.Sites,
    val query: String = "",
    val syncing: Boolean = false,
    val syncingDone: Int = 0,
    val syncingTotal: Int? = null,
)

/**
 * Places' read side over the shared read store (ADR 0075, A-20 FAH-794): Dive sites and Dive centres are cached by
 * the full sync, so the lists read online or offline like the logbook. The segment and search query stay here so they
 * survive a rotation; a change of User clears everything.
 */
class PlacesViewModel(
    private val store: StorePlaces,
    private val revision: StateFlow<Long>,
    private val offlineState: StateFlow<Boolean>,
    private val syncProgress: StateFlow<SyncProgress>,
    private val refreshSync: suspend () -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow(PlacesUiState())
    val state: StateFlow<PlacesUiState> = _state.asStateFlow()

    private var loadedFor: String? = null
    private var read = PlacesRead(PlacesSnapshot(emptyList(), emptyList()), null, null, false, false)
    private var loadJob: Job? = null
    private var loadSeq = 0
    private var refreshJob: Job? = null
    private var observing: Job? = null
    private var refreshing = false
    private var failed = false
    private var observedSyncing = false

    /** Reads Places once for this User and starts the sync when either list has not been synced yet. */
    fun start(userId: String) {
        if (loadedFor == userId) return
        loadedFor = userId
        observe()
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val fresh = load()
            if (loadedFor != null && fresh != null && !allDone(fresh) && !offlineState.value && !syncProgress.value.syncing) {
                loadFromSync()
            }
        }
    }

    fun retry() = loadFromSync()

    /** Forgets the previous User's lists, segment and query (client contract §1 Security). */
    fun forget() {
        loadedFor = null
        loadSeq += 1
        loadJob?.cancel()
        refreshJob?.cancel()
        observing?.cancel()
        loadJob = null
        refreshJob = null
        observing = null
        refreshing = false
        failed = false
        observedSyncing = false
        read = PlacesRead(PlacesSnapshot(emptyList(), emptyList()), null, null, false, false)
        _state.value = PlacesUiState()
    }

    fun selectSegment(segment: PlacesSegment) {
        _state.update { it.copy(segment = segment) }
        applyState()
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    private fun observe() {
        observing?.cancel()
        observing = viewModelScope.launch {
            launch {
                revision.drop(1).collect { load() }
            }
            launch {
                offlineState.collect {
                    if (!offlineState.value) failed = false
                    applyState()
                }
            }
            launch {
                syncProgress.collect { progress ->
                    val wasSyncing = observedSyncing
                    observedSyncing = progress.syncing
                    if (progress.syncing) {
                        failed = false
                    } else if (wasSyncing && !allDone(read) && !offlineState.value) {
                        failed = true
                    }
                    val countsMoved = progress.storedDiveSites != read.snapshot.sites.size.toLong() ||
                        progress.storedDiveCentres != read.snapshot.centres.size.toLong()
                    if (countsMoved) load() else applyState()
                }
            }
        }
    }

    private fun loadFromSync() {
        refreshJob?.cancel()
        refreshing = true
        failed = false
        _state.update { it.copy(loading = true, error = false, never = false) }
        refreshJob = viewModelScope.launch {
            try {
                refreshSync()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The state below says what happened; the store stays the source.
            } finally {
                refreshing = false
            }
            load()
            if (!allDone(read) && !offlineState.value) failed = true
            applyState()
        }
    }

    private suspend fun load(): PlacesRead? {
        val seq = ++loadSeq
        val fresh = readStore()
        if (seq != loadSeq) return null
        read = fresh
        if (allDone(fresh)) failed = false
        _state.update { it.copy(sites = fresh.snapshot.sites, centres = fresh.snapshot.centres) }
        applyState()
        return fresh
    }

    private fun applyState() {
        val segment = _state.value.segment
        val syncedAt = if (segment == PlacesSegment.Sites) read.sitesSyncedAt else read.centresSyncedAt
        val done = if (segment == PlacesSegment.Sites) read.sitesDone else read.centresDone
        val hasData = syncedAt != null
        val offline = offlineState.value
        val progress = syncProgress.value
        val syncingNow = progress.syncing
        val loading = !hasData && (refreshing || syncingNow || (!failed && !offline))
        val never = !hasData && !loading && offline
        val error = !hasData && !loading && !offline && failed
        val syncing = syncingNow && hasData && !done
        val syncingDone = if (segment == PlacesSegment.Sites) {
            progress.storedDiveSites.toInt()
        } else {
            progress.storedDiveCentres.toInt()
        }
        val syncingTotal = if (segment == PlacesSegment.Sites) {
            progress.totalDiveSites?.toInt()
        } else {
            progress.totalDiveCentres?.toInt()
        }
        _state.update {
            it.copy(
                loading = loading,
                syncedAt = if (hasData) syncedAt else null,
                offline = hasData && offline,
                never = never,
                error = error,
                syncing = syncing,
                syncingDone = syncingDone,
                syncingTotal = syncingTotal,
            )
        }
    }

    private fun allDone(read: PlacesRead): Boolean = read.sitesDone && read.centresDone

    private suspend fun readStore(): PlacesRead = withContext(ioDispatcher) { store.read() }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PlacesViewModel(
                    store = container.storePlaces,
                    revision = container.syncRevision,
                    offlineState = container.syncOffline,
                    syncProgress = container.syncProgress,
                    refreshSync = { container.refreshNow() },
                )
            }
        }
    }
}
