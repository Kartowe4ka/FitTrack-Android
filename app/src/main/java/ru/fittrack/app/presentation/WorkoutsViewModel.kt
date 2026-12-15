package ru.fittrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.fittrack.app.data.WorkoutService
import timber.log.Timber

/** ViewModel — тонкий адаптер: наблюдение Room -> состояние, UI -> Actions. */
class WorkoutsViewModel(private val service: WorkoutService) : ViewModel() {
    private val mutableState = MutableStateFlow(WorkoutsState(onlineEnabled = service.onlineEnabled))
    val state = mutableState.asStateFlow()
    private val messages = Channel<String>(Channel.BUFFERED)
    val events = messages.receiveAsFlow()
    private var requestCounter = 0L

    init {
        viewModelScope.launch(CoroutineName("fittrack-room-observer")) {
            service.observe().collect { dispatch(WorkoutsAction.LocalChanged(it)) }
        }
        viewModelScope.launch(CoroutineName("fittrack-pending-observer")) {
            service.observePendingCount().collect { dispatch(WorkoutsAction.PendingChanged(it)) }
        }
        dispatch(WorkoutsAction.Refresh)
    }

    fun dispatch(action: WorkoutsAction) {
        mutableState.update { reduceWorkouts(it, action) }
        when (action) {
            WorkoutsAction.Refresh -> {
                val id = ++requestCounter
                dispatch(WorkoutsAction.StartLoading(id))
                viewModelScope.launch(CoroutineName("fittrack-refresh")) {
                    try {
                        service.initialize()
                        service.refresh()
                        dispatch(WorkoutsAction.RefreshCompleted(id))
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Timber.e(error, "Remote refresh failed; Room cache retained")
                        dispatch(WorkoutsAction.LoadFailed(id, "Не удалось обновить сервер"))
                        messages.send("Сеть недоступна. Локальные тренировки сохранены")
                    }
                }
            }
            is WorkoutsAction.Save -> perform("fittrack-save") { service.save(action.item) }
            is WorkoutsAction.Delete -> perform("fittrack-delete") { service.delete(action.uid) }
            is WorkoutsAction.ToggleDone -> perform("fittrack-toggle") { service.toggle(action.uid) }
            is WorkoutsAction.StartLoading, is WorkoutsAction.RefreshCompleted,
            is WorkoutsAction.LoadFailed, is WorkoutsAction.LocalChanged,
            is WorkoutsAction.PendingChanged, is WorkoutsAction.FilterChanged -> Unit
        }
    }

    private fun perform(label: String, operation: suspend () -> Unit) {
        viewModelScope.launch(CoroutineName(label)) {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.e(error, "Write saved locally, synchronization deferred")
                messages.send("Данные сохранены локально. Синхронизацию можно повторить")
            }
        }
    }
}
