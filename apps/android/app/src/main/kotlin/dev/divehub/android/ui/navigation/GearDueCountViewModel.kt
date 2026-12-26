package dev.divehub.android.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.divehub.android.AppContainer
import dev.divehub.shared.equipment.EquipmentDueSource
import dev.divehub.shared.equipment.EquipmentDueState
import dev.divehub.shared.equipment.StoreGear
import dev.divehub.shared.equipment.dueServiceCount
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Gear bar item's due-service count (ADR 0034, FAH-959): the length of the shared online due list when it
 * answers, and the stored equipment the Gear screen reads offline (ADR 0075). Null means nothing is loaded yet; 0
 * means nothing is due. It follows the sync revision so a refresh updates the bar without leaving the current screen.
 * A refresh keeps the shown count until the fetch answers; the stored count is used only when nothing is shown yet,
 * offline, or the fetch fails (FAH-979).
 */
class GearDueCountViewModel(
    private val store: StoreGear,
    private val source: EquipmentDueSource,
    private val revision: StateFlow<Long>,
    private val offline: StateFlow<Boolean>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _dueCount = MutableStateFlow<Int?>(null)
    val dueCount: StateFlow<Int?> = _dueCount.asStateFlow()

    private var loadedFor: String? = null
    private var observing: Job? = null
    private var storedJob: Job? = null

    fun start(userId: String) {
        if (loadedFor == userId) return
        loadedFor = userId
        observing?.cancel()
        observing = viewModelScope.launch {
            launch { revision.drop(1).collect { refresh() } }
            launch { offline.drop(1).collect { refresh() } }
            launch { source.state.collect { onSourceState(it) } }
            refresh()
        }
    }

    /** Forgets the previous User's count (client contract §1 Security). */
    fun forget() {
        loadedFor = null
        observing?.cancel()
        storedJob?.cancel()
        observing = null
        storedJob = null
        _dueCount.value = null
        source.forget()
    }

    private fun refresh() {
        if (offline.value || _dueCount.value == null) showStored()
        source.refresh()
    }

    private fun onSourceState(state: EquipmentDueState) {
        when {
            state.error -> showStored()
            state.loading -> if (_dueCount.value == null) showStored()
            state.loaded -> _dueCount.value = state.due.size
            else -> _dueCount.value = null
        }
    }

    private fun showStored() {
        storedJob?.cancel()
        storedJob = viewModelScope.launch {
            val stored = withContext(ioDispatcher) {
                val gear = store.read()
                if (gear.syncedAt == null) null else gear.snapshot.dueServiceCount()
            }
            if (offline.value || source.state.value.error || _dueCount.value == null) {
                _dueCount.value = stored
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GearDueCountViewModel(
                    store = container.storeGear,
                    source = container.equipmentDue,
                    revision = container.syncRevision,
                    offline = container.syncOffline,
                )
            }
        }
    }
}
