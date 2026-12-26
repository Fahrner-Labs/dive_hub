package dev.divehub.android.ui.gear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.divehub.android.AppContainer
import dev.divehub.shared.equipment.GearRead
import dev.divehub.shared.equipment.GearSnapshot
import dev.divehub.shared.equipment.StoreGear
import dev.divehub.shared.sync.SyncProgress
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

/** The Gear list's two status tabs (A-21). */
enum class GearTab { InUse, PastGear }

/**
 * What the Gear screen draws. [snapshot] and [syncedAt] come from the store; [offline] marks a refresh that got no
 * answer while cached data stays on screen, [never] is offline with nothing synced yet and [error] a failed sync with
 * nothing cached.
 */
data class GearUiState(
    val loading: Boolean = true,
    val snapshot: GearSnapshot? = null,
    val syncedAt: String? = null,
    val offline: Boolean = false,
    val never: Boolean = false,
    val error: Boolean = false,
    val tab: GearTab = GearTab.InUse,
    val selectedDiverIds: Set<String> = emptySet(),
)

/**
 * Gear's read side over the shared read store (ADR 0075, A-21 FAH-795): sync writes each Diver's equipment, so the
 * screen reads it offline like the logbook. The filter and tab stay here so they survive a rotation; a change of User
 * clears everything.
 */
class GearViewModel(
    private val store: StoreGear,
    private val revision: StateFlow<Long>,
    private val offlineState: StateFlow<Boolean>,
    private val syncProgress: StateFlow<SyncProgress>,
    private val refreshSync: suspend () -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow(GearUiState())
    val state: StateFlow<GearUiState> = _state.asStateFlow()

    private var loadedFor: String? = null
    private var read = GearRead(GearSnapshot(emptyList()), null)
    private var refreshJob: Job? = null
    private var observing: Job? = null
    private var refreshing = false
    private var failed = false
    private var observedSyncing = false

    /** Reads Gear once for this User and starts the first sync when the store holds nothing yet. */
    fun start(userId: String) {
        if (loadedFor == userId) return
        loadedFor = userId
        observe()
        viewModelScope.launch {
            load()
            val current = _state.value
            if (current.syncedAt == null && !offlineState.value && !syncProgress.value.syncing) {
                loadFromSync()
            }
        }
    }

    fun refresh() = loadFromSync()

    fun retry() = loadFromSync()

    /** Forgets the previous User's gear, filter and tab (client contract §1 Security). */
    fun forget() {
        loadedFor = null
        refreshJob?.cancel()
        observing?.cancel()
        refreshJob = null
        observing = null
        refreshing = false
        failed = false
        observedSyncing = false
        read = GearRead(GearSnapshot(emptyList()), null)
        _state.value = GearUiState()
    }

    fun selectTab(tab: GearTab) {
        _state.update { it.copy(tab = tab) }
    }

    fun toggleDiver(diverId: String) {
        _state.update { current ->
            val selected = if (diverId in current.selectedDiverIds) {
                current.selectedDiverIds - diverId
            } else {
                current.selectedDiverIds + diverId
            }
            current.copy(selectedDiverIds = selected)
        }
    }

    private fun observe() {
        observing?.cancel()
        observing = viewModelScope.launch {
            launch {
                revision.collect { load() }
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
                    } else if (wasSyncing && read.syncedAt == null && !offlineState.value) {
                        failed = true
                    }
                    applyState()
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
            if (read.syncedAt == null && !offlineState.value) failed = true
            applyState()
        }
    }

    private suspend fun load() {
        val fresh = readStore()
        val ids = fresh.snapshot.divers.map { it.id }.toSet()
        val previous = _state.value.selectedDiverIds
        val selected = if (previous.isEmpty()) ids else previous.intersect(ids).ifEmpty { ids }
        read = fresh
        if (fresh.syncedAt != null) failed = false
        _state.update {
            it.copy(
                snapshot = fresh.snapshot,
                syncedAt = fresh.syncedAt,
                selectedDiverIds = selected,
            )
        }
        applyState()
    }

    private fun applyState() {
        val hasData = read.syncedAt != null
        val offline = offlineState.value
        val syncing = syncProgress.value.syncing
        val loading = !hasData && (refreshing || syncing)
        val never = !hasData && !loading && offline
        val error = !hasData && !loading && !offline && failed
        _state.update {
            it.copy(
                loading = loading,
                snapshot = if (hasData) read.snapshot else null,
                syncedAt = if (hasData) read.syncedAt else null,
                offline = hasData && offline,
                never = never,
                error = error,
            )
        }
    }

    private suspend fun readStore(): GearRead = withContext(ioDispatcher) { store.read() }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GearViewModel(
                    store = container.storeGear,
                    revision = container.syncRevision,
                    offlineState = container.syncOffline,
                    syncProgress = container.syncProgress,
                    refreshSync = { container.refreshNow() },
                )
            }
        }
    }
}
