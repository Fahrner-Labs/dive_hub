package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentDue
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The shared online due list: Home's Next step and the Gear bar count read the same answer (ADR 0034). */
data class EquipmentDueState(
    val due: List<EquipmentDue> = emptyList(),
    val loading: Boolean = false,
    val error: Boolean = false,
    val loaded: Boolean = false,
)

/**
 * One source for `GET /api/equipment/due` (FAH-979): a Home refresh, a Home Try again or a sync revision fetches
 * once and updates both Home's Next step and the Gear bar count. Offline skips the request.
 */
@OptIn(ExperimentalAtomicApi::class)
class EquipmentDueSource(
    private val fetchDue: suspend () -> List<EquipmentDue>,
    private val offline: StateFlow<Boolean>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val _state = MutableStateFlow(EquipmentDueState())
    val state: StateFlow<EquipmentDueState> = _state.asStateFlow()

    private val lock = AtomicInt(0)
    private var job: Job? = null
    private var epoch = 0L

    internal var onBeforeStart: (() -> Unit)? = null

    private inline fun <T> withLock(block: () -> T): T {
        while (!lock.compareAndSet(0, 1)) {
        }
        try {
            return block()
        } finally {
            lock.store(0)
        }
    }

    fun refresh() {
        if (offline.value) {
            var cancelled: Job? = null
            withLock {
                epoch += 1
                cancelled = job
                job = null
                _state.update { it.copy(loading = false, error = true) }
            }
            cancelled?.cancel()
            return
        }
        var started: Job? = null
        withLock {
            if (job?.isCompleted == false) return
            val myEpoch = epoch
            _state.update { it.copy(loading = true, error = false) }
            val newJob = scope.launch(start = CoroutineStart.LAZY) {
                val items = try {
                    withContext(ioDispatcher) { fetchDue() }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                currentCoroutineContext().ensureActive()
                withLock {
                    if (epoch != myEpoch) return@withLock
                    _state.update { current ->
                        if (items == null) {
                            current.copy(loading = false, error = true)
                        } else {
                            current.copy(due = items, loading = false, error = false, loaded = true)
                        }
                    }
                }
            }
            job = newJob
            started = newJob
        }
        onBeforeStart?.invoke()
        started?.start()
    }

    /** Forgets the previous User's due list (client contract §1 Security). */
    fun forget() {
        var cancelled: Job? = null
        withLock {
            epoch += 1
            cancelled = job
            job = null
            _state.value = EquipmentDueState()
        }
        cancelled?.cancel()
    }
}
