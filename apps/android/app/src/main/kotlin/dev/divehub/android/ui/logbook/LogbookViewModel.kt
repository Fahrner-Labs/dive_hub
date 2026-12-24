package dev.divehub.android.ui.logbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.divehub.android.AppContainer
import dev.divehub.android.ui.followStoreWrites
import dev.divehub.api.models.DiveListView
import dev.divehub.api.models.DiveListViewCounts
import dev.divehub.shared.DiveHubException
import dev.divehub.shared.NoAnswerException
import dev.divehub.shared.logbook.LogbookFilter
import dev.divehub.shared.logbook.LogbookPaging
import dev.divehub.shared.logbook.LogbookRead
import dev.divehub.shared.logbook.LogbookRepository
import dev.divehub.shared.logbook.ProviderDirectory
import dev.divehub.shared.logbook.StoreLogbook
import dev.divehub.shared.logbook.toggleFilter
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

/** What the logbook screen draws; `error` is a code the UI translates, never the server's English text. */
data class LogbookUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    /**
     * The active filters must be answered by the API, which still reads a page at a time; the list appends the next
     * page as the User nears the end. Every filter the store holds is read whole, so the list is continuous.
     */
    val paged: Boolean = false,
    val filters: Set<LogbookFilter> = emptySet(),
    val data: DiveListView? = null,
    /**
     * The counts from the last read. Kept while a filter read has no list yet, so the filter action and its
     * badge stay on screen instead of blinking out.
     */
    val lastCounts: DiveListViewCounts? = null,
    val providers: ProviderDirectory = ProviderDirectory.EMPTY,
    val error: String? = null,
    /** No answer at all: offline, or the instance cannot be reached (client contract §2). */
    val offline: Boolean = false,
    /** The live hint stream is delivering; the list stays quiet instead of showing "Last synced …". */
    val connected: Boolean = false,
    /** The store's last successful sync; the list's "Last synced …" line. Null before the first sync. */
    val syncedAt: String? = null,
    /** Dives with Recordings whose sample series are still syncing (phase 3); the per-row marker reads it. */
    val profilePending: Set<String> = emptySet(),
    /** A server-only filter was applied offline, so the stored list is shown without it. */
    val filterUnavailable: Boolean = false,
    /** The sync's phase counts while the first page is still syncing; null until the first report. */
    val syncProgress: SyncProgress? = null,
    /** A later API page is in flight for a server-answered filter. */
    val loadingPage: Boolean = false,
    /** The last later-page request failed; the rows already shown stay and the footer offers a retry. */
    val pageError: Boolean = false,
    /**
     * The offset of the next API page for a server-answered filter; null before the first read and for the stored
     * list.
     */
    val nextPageOffset: Int? = null,
) {
    /** Whether a server-answered filter has pages the API has not sent yet. */
    val hasMore: Boolean
        get() {
            val view = data ?: return false
            return paged && (nextPageOffset ?: view.dives.size) < view.total
        }
}

private data class LogbookReadResult(val read: LogbookRead, val pagesRead: Int = 0)

/**
 * The read-only logbook (ADR 0040): the Diver's whole stored list under its month groups, the "Show only" filters and
 * the Provider names they and the rows show. The store is the source (FAH-277), read whole; the two Push-backed
 * filters are fetched online one page at a time and said unavailable offline, appending each page as the list nears
 * its end. All list maths is in `shared/logbook`; this only holds what the screen last read.
 */
class LogbookViewModel(
    private val store: StoreLogbook,
    private val api: LogbookRepository,
    private val revision: StateFlow<Long>,
    private val offlineState: StateFlow<Boolean>,
    private val connectedState: StateFlow<Boolean>,
    private val syncProgress: StateFlow<SyncProgress>,
    private val refreshSync: suspend () -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow(LogbookUiState())
    val state: StateFlow<LogbookUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var moreJob: Job? = null
    private var observing: Job? = null
    private var offlineJob: Job? = null
    private var connectedJob: Job? = null
    private var progressJob: Job? = null
    private var providers: ProviderDirectory? = null
    private var loadedFor: String? = null

    /** A pull-to-refresh owns the spinner and reads once at its end; revisions it writes are not followed again. */
    private var gestureSeq = 0L
    private var activeGesture = 0L
    private var readSeq = 0L
    private var currentRead = 0L
    private var followedRevision = 0L

    /**
     * Reads the list for this User once; a different User (or a sign-in again) starts from nothing. The scroll position
     * is the list's own saved state, so there is no page to restore here.
     */
    fun start(userId: String) {
        if (loadedFor == userId) return
        loadedFor = userId
        providers = null
        activeGesture = 0L
        _state.value = LogbookUiState()
        observe()
        load(filters = emptySet())
    }

    /**
     * Starts the read Home shows: the whole logbook, never a filter left on the Logbook screen from an earlier visit
     * (the Logbook's filtered list would narrow Home's recent dives and could read as an empty logbook).
     */
    fun startForHome(userId: String) {
        start(userId)
        if (_state.value.filters.isNotEmpty()) showAll()
    }

    /** Forgets everything about the previous User (client contract §1 Security). */
    fun forget() {
        loadedFor = null
        providers = null
        activeGesture = 0L
        currentRead = ++readSeq
        loadJob?.cancel()
        moreJob?.cancel()
        observing?.cancel()
        offlineJob?.cancel()
        connectedJob?.cancel()
        progressJob?.cancel()
        _state.value = LogbookUiState()
    }

    fun refresh() {
        loadJob?.cancel()
        moreJob?.cancel()
        // Claim the spinner before the job runs, so a follow that arrives meanwhile cannot replace the gesture.
        val token = ++gestureSeq
        activeGesture = token
        loadJob = viewModelScope.launch {
            _state.update { it.copy(refreshing = true, error = null, loadingPage = false, pageError = false) }
            try {
                refreshSync()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The store stays the source; the cached page below is still worth showing.
            }
            if (activeGesture != token) return@launch
            // Everything this gesture wrote is read below; the debounced follow-up would read it again.
            followedRevision = revision.value
            try {
                read(_state.value.filters, refreshing = true, keepData = true)
            } finally {
                if (activeGesture == token) activeGesture = 0L
            }
            // A write that landed while this gesture's read ran was skipped by the guard; reread it once.
            if (revision.value > followedRevision) {
                followedRevision = revision.value
                read(_state.value.filters, refreshing = false, keepData = true)
            }
        }
    }

    fun retry() = refresh()

    fun toggle(filter: LogbookFilter) = load(filters = toggleFilter(_state.value.filters, filter))

    fun showAll() = load(filters = emptySet())

    /**
     * Appends the next API page for a server-answered filter, or retries the failed one. The rows already shown stay
     * on screen while it reads and when it fails.
     */
    fun loadMore() {
        val snapshot = _state.value
        val data = snapshot.data ?: return
        if (!snapshot.paged || snapshot.loadingPage || !snapshot.hasMore) return
        val filters = snapshot.filters
        val page = snapshot.nextPageOffset?.let(LogbookPaging::nextPage)
            ?: LogbookPaging.nextPage(data.dives.size)
        val generation = currentRead
        _state.update { it.copy(loadingPage = true, pageError = false) }
        moreJob?.cancel()
        moreJob = viewModelScope.launch {
            val result = try {
                withContext(ioDispatcher) { readServerFilteredPage(page, filters) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: DiveHubException) {
                if (currentRead == generation) _state.update { it.copy(loadingPage = false, pageError = true) }
                return@launch
            } catch (_: NoAnswerException) {
                if (currentRead == generation) _state.update { it.copy(loadingPage = false, pageError = true) }
                return@launch
            }
            if (currentRead != generation) return@launch
            val current = _state.value.data ?: return@launch
            if (result.data.dives.isEmpty()) {
                _state.update { it.copy(loadingPage = false, pageError = true) }
                return@launch
            }
            val merged = LogbookPaging.append(current, result.data)
            _state.update {
                it.copy(
                    data = merged,
                    lastCounts = merged.counts,
                    syncedAt = result.syncedAt,
                    profilePending = result.profilePending,
                    offline = offlineState.value,
                    loadingPage = false,
                    pageError = false,
                    nextPageOffset = LogbookPaging.offset(page + 1),
                )
            }
        }
    }

    private fun load(filters: Set<LogbookFilter>) {
        loadJob?.cancel()
        moreJob?.cancel()
        activeGesture = 0L
        loadJob = viewModelScope.launch { read(filters, refreshing = false, keepData = false) }
    }

    private suspend fun read(filters: Set<LogbookFilter>, refreshing: Boolean, keepData: Boolean) {
        moreJob?.cancel()
        // A newer read replaces this one; nothing this read lands may overwrite the page that replaced it.
        val generation = ++readSeq
        currentRead = generation
        val keepNotice = keepData && _state.value.data == null
        val keepRows = if (keepData) _state.value.data?.dives?.size ?: 0 else 0
        // The store answers every filter it holds with the whole list; only the two Push-backed ones page.
        val paged = !store.canAnswer(filters)
        _state.update {
            it.copy(
                // A read that drops the list shows the loading state until the new list lands, never an empty page.
                loading = if (keepData) it.loading || it.data == null else true,
                refreshing = refreshing,
                paged = paged,
                filters = filters,
                data = if (keepData) it.data else null,
                // A silent reread must not turn an error or offline notice into an empty list.
                error = if (keepNotice) it.error else null,
                filterUnavailable = if (keepNotice) it.filterUnavailable else false,
                loadingPage = false,
                pageError = false,
                nextPageOffset = if (keepData) it.nextPageOffset else null,
            )
        }
        val result = try {
            withContext(ioDispatcher) {
                if (paged) readServerFiltered(filters, keepRows) else LogbookReadResult(store.list(filters))
            }
        } catch (error: DiveHubException) {
            if (currentRead != generation) return
            _state.update { it.copy(loading = false, refreshing = false, error = error.code, offline = false) }
            return
        } catch (_: NoAnswerException) {
            // The server-only filter needs a connection; show the stored list without it rather than "no connection".
            val cached = withContext(ioDispatcher) { store.list(store.storedFilters(filters)) }
            if (currentRead != generation) return
            val preSync = cached.syncedAt == null && cached.data.total == 0
            _state.update {
                it.copy(
                    loading = false,
                    refreshing = false,
                    paged = false,
                    data = if (preSync) null else cached.data,
                    loadingPage = false,
                    pageError = false,
                    nextPageOffset = null,
                    lastCounts = if (preSync) it.lastCounts else cached.data.counts,
                    syncedAt = if (preSync) null else cached.syncedAt,
                    profilePending = cached.profilePending,
                    offline = true,
                    filterUnavailable = !store.canAnswer(filters),
                )
            }
            return
        }
        // A page change, filter change or newer read owns the state now.
        if (currentRead != generation) return
        // Until the first sync has finished the list stays in the syncing state, even once phase one has written rows.
        if (result.read.syncedAt == null && (result.read.data.total == 0 || syncProgress.value.syncing)) {
            _state.update {
                it.copy(
                    loading = !offlineState.value,
                    refreshing = false,
                    data = null,
                    syncedAt = null,
                    profilePending = result.read.profilePending,
                    offline = offlineState.value,
                    loadingPage = false,
                    pageError = false,
                    nextPageOffset = if (paged) LogbookPaging.offset(result.pagesRead + 1) else null,
                )
            }
            return
        }
        _state.update {
            it.copy(
                loading = false,
                refreshing = false,
                data = result.read.data,
                lastCounts = result.read.data.counts,
                syncedAt = result.read.syncedAt,
                profilePending = result.read.profilePending,
                offline = offlineState.value,
                error = null,
                filterUnavailable = false,
                loadingPage = false,
                pageError = false,
                nextPageOffset = if (paged) LogbookPaging.offset(result.pagesRead + 1) else null,
            )
        }
        val directory = providers ?: api.providers().also {
            if (it.names.isNotEmpty() || it.connected.isNotEmpty()) providers = it
        }
        if (currentRead != generation) return
        _state.update { it.copy(providers = directory) }
    }

    /**
     * The two Push-backed filters go to the API, which still pages; everything else comes from the store whole.
     * A keep-data reread (a follow or refresh) reads at least [minRows] rows so appended pages stay on screen.
     */
    private suspend fun readServerFiltered(filters: Set<LogbookFilter>, minRows: Int): LogbookReadResult {
        var pagesRead = 1
        var read = readServerFilteredPage(pagesRead, filters)
        while (
            read.data.dives.isNotEmpty() &&
            read.data.dives.size < minRows &&
            read.data.dives.size < read.data.total
        ) {
            val nextPage = pagesRead + 1
            val next = readServerFilteredPage(nextPage, filters)
            if (next.data.dives.isEmpty()) break
            pagesRead = nextPage
            read = read.copy(
                data = LogbookPaging.append(read.data, next.data),
                syncedAt = next.syncedAt,
                profilePending = next.profilePending,
            )
        }
        return LogbookReadResult(read, pagesRead)
    }

    private suspend fun readServerFilteredPage(page: Int, filters: Set<LogbookFilter>): LogbookRead {
        val data = api.page(page, filters)
        val context = store.context()
        return LogbookRead(data = data, syncedAt = context.syncedAt, profilePending = context.profilePending)
    }

    private fun observe() {
        observing?.cancel()
        offlineJob?.cancel()
        connectedJob?.cancel()
        progressJob?.cancel()
        followedRevision = revision.value
        observing = viewModelScope.launch {
            revision.followStoreWrites().collect { value ->
                if (activeGesture != 0L || value <= followedRevision) return@collect
                followedRevision = value
                // One read path: a follow read replaces the one in flight, so an older snapshot cannot land last.
                loadJob?.cancel()
                loadJob = viewModelScope.launch {
                    read(_state.value.filters, refreshing = false, keepData = true)
                }
            }
        }
        offlineJob = viewModelScope.launch {
            offlineState.collect { offline ->
                _state.update { current ->
                    // Coming back online with nothing to show returns to the loading state, never an empty background.
                    val loading = current.loading ||
                        (!offline && current.data == null && current.error == null)
                    current.copy(offline = offline, loading = loading)
                }
            }
        }
        connectedJob = viewModelScope.launch {
            connectedState.collect { connected -> _state.update { it.copy(connected = connected) } }
        }
        progressJob = viewModelScope.launch {
            syncProgress.collect { progress -> _state.update { it.copy(syncProgress = progress) } }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                LogbookViewModel(
                    store = container.storeLogbook,
                    api = container.logbook,
                    revision = container.syncRevision,
                    offlineState = container.syncOffline,
                    connectedState = container.syncConnected,
                    syncProgress = container.syncProgress,
                    refreshSync = { container.refreshNow() },
                )
            }
        }
    }
}
