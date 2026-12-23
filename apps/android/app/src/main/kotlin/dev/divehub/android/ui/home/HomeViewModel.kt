package dev.divehub.android.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.divehub.android.AppContainer
import dev.divehub.api.models.EquipmentDue
import dev.divehub.shared.equipment.EquipmentDueRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * What Home's Next step draws: the due schedules worst first (ADR 0034, `GET /api/equipment/due`). The block stays
 * absent while loading and when nothing is due; [error] shows the partial warning with Try again (F3).
 */
data class HomeDueState(
    val due: List<EquipmentDue> = emptyList(),
    val error: Boolean = false,
)

/**
 * Home's Next step data. The dives and figures stay in [dev.divehub.android.ui.logbook.LogbookViewModel], which
 * reads the local store; this only fetches the equipment schedules that need attention.
 */
class HomeViewModel(
    private val fetchDue: suspend () -> List<EquipmentDue>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _due = MutableStateFlow(HomeDueState())
    val due: StateFlow<HomeDueState> = _due.asStateFlow()

    private var loadedFor: String? = null
    private var job: Job? = null

    /** Reads the schedules once for this User; a later visit keeps the last answer until a refresh. */
    fun start(userId: String) {
        if (loadedFor == userId) return
        loadedFor = userId
        load()
    }

    fun refresh() = load()

    fun retry() = load()

    /** Forgets the previous User's due schedules (client contract §1 Security). */
    fun forget() {
        loadedFor = null
        job?.cancel()
        job = null
        _due.value = HomeDueState()
    }

    private fun load() {
        job?.cancel()
        _due.value = HomeDueState()
        job = viewModelScope.launch {
            val items = try {
                withContext(ioDispatcher) { fetchDue() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            _due.value = if (items == null) HomeDueState(error = true) else HomeDueState(due = items)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                HomeViewModel(fetchDue = { EquipmentDueRepository(container.session.client).due() })
            }
        }
    }
}
