package dev.divehub.android.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.divehub.android.AppContainer
import dev.divehub.api.models.EquipmentDue
import dev.divehub.shared.equipment.EquipmentDueRepository
import dev.divehub.shared.equipment.StoreGear
import dev.divehub.shared.equipment.dueServiceCount
import kotlinx.coroutines.CancellationException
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
 * The Gear bar item's due-service count (ADR 0034, FAH-959): the length of the online due list when it answers, and
 * the stored equipment the Gear screen reads offline (ADR 0075). Null means nothing is loaded yet; 0 means nothing
 * is due. It follows the sync revision so a refresh updates the bar without leaving the current screen.
 */
class GearDueCountViewModel(
    private val store: StoreGear,
    private val fetchDue: suspend () -> List<EquipmentDue>,
    private val revision: StateFlow<Long>,
    private val offline: StateFlow<Boolean>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _dueCount = MutableStateFlow<Int?>(null)
    val dueCount: StateFlow<Int?> = _dueCount.asStateFlow()

    private var loadedFor: String? = null
    private var observing: Job? = null
    private var refreshJob: Job? = null

    fun start(userId: String) {
        if (loadedFor == userId) return
        loadedFor = userId
        observing?.cancel()
        observing = viewModelScope.launch {
            launch { revision.drop(1).collect { refresh() } }
            launch { offline.drop(1).collect { refresh() } }
            refresh()
        }
    }

    /** Forgets the previous User's count (client contract §1 Security). */
    fun forget() {
        loadedFor = null
        observing?.cancel()
        refreshJob?.cancel()
        observing = null
        refreshJob = null
        _dueCount.value = null
    }

    private fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val stored = withContext(ioDispatcher) {
                val gear = store.read()
                if (gear.syncedAt == null) null else gear.snapshot.dueServiceCount()
            }
            _dueCount.value = stored
            if (offline.value) return@launch
            val online = try {
                withContext(ioDispatcher) { fetchDue().size }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            if (online != null) _dueCount.value = online
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GearDueCountViewModel(
                    store = container.storeGear,
                    fetchDue = { EquipmentDueRepository(container.session.client).due() },
                    revision = container.syncRevision,
                    offline = container.syncOffline,
                )
            }
        }
    }
}
