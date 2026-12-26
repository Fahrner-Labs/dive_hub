package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentDue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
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
class EquipmentDueSource(
    private val fetchDue: suspend () -> List<EquipmentDue>,
    private val offline: StateFlow<Boolean>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val _state = MutableStateFlow(EquipmentDueState())
    val state: StateFlow<EquipmentDueState> = _state.asStateFlow()

    private var job: Job? = null

    fun refresh() {
        if (offline.value) {
            job?.cancel()
            job = null
            _state.update { it.copy(loading = false, error = true) }
            return
        }
        if (job?.isActive == true) return
        _state.update { it.copy(loading = true, error = false) }
        job = scope.launch {
            val items = try {
                withContext(ioDispatcher) { fetchDue() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            currentCoroutineContext().ensureActive()
            _state.update { current ->
                if (items == null) {
                    current.copy(loading = false, error = true)
                } else {
                    current.copy(due = items, loading = false, error = false, loaded = true)
                }
            }
        }
    }

    /** Forgets the previous User's due list (client contract §1 Security). */
    fun forget() {
        job?.cancel()
        job = null
        _state.value = EquipmentDueState()
    }
}
