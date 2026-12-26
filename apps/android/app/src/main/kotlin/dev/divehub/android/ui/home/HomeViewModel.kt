package dev.divehub.android.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.divehub.android.AppContainer
import dev.divehub.api.models.EquipmentDue
import dev.divehub.shared.equipment.EquipmentDueSource
import dev.divehub.shared.equipment.EquipmentDueState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
 * reads the local store; this only reads the equipment schedules that need attention from the shared due source.
 */
class HomeViewModel(
    private val source: EquipmentDueSource,
) : ViewModel() {
    private val _due = MutableStateFlow(HomeDueState())
    val due: StateFlow<HomeDueState> = _due.asStateFlow()

    private var loadedFor: String? = null
    private var observing: Job? = null

    /** Reads the schedules once for this User; a later visit keeps the last answer until a refresh. */
    fun start(userId: String) {
        if (loadedFor == userId) return
        loadedFor = userId
        observing?.cancel()
        _due.value = HomeDueState()
        observing = viewModelScope.launch {
            launch { source.state.collect { _due.value = it.toHomeDueState() } }
            source.refresh()
        }
    }

    fun refresh() = source.refresh()

    fun retry() = source.refresh()

    /** Forgets the previous User's due schedules (client contract §1 Security). */
    fun forget() {
        loadedFor = null
        observing?.cancel()
        observing = null
        source.forget()
        _due.value = HomeDueState()
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(source = container.equipmentDue) }
        }
    }
}

private fun EquipmentDueState.toHomeDueState(): HomeDueState = when {
    loading -> HomeDueState()
    error -> HomeDueState(error = true)
    loaded -> HomeDueState(due = due)
    else -> HomeDueState()
}
