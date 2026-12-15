package ru.fittrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import ru.fittrack.app.data.WorkoutService
import timber.log.Timber

/** MVI-исполнитель: интерфейс отправляет Action, но не меняет State напрямую. */
class WorkoutsViewModel(private val service: WorkoutService) : ViewModel() {
    private val mutableState = MutableStateFlow(WorkoutsState())
    val state = mutableState.asStateFlow()
    private val messages = Channel<String>(Channel.BUFFERED)
    val events = messages.receiveAsFlow() // Без replay после поворота экрана.
    private var requestCounter = 0L

    init {
        viewModelScope.launch {
            try {
                service.observe().collect { items ->
                    dispatch(WorkoutsAction.DataLoaded(requestCounter, items))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.e(error, "Observation failed")
                messages.send("Ошибка наблюдения за тренировками")
            }
        }
        dispatch(WorkoutsAction.Refresh)
    }

    fun dispatch(action: WorkoutsAction) {
        mutableState.value = reduceWorkouts(mutableState.value, action)
        when (action) {
            WorkoutsAction.Refresh -> {
                val id = ++requestCounter
                dispatch(WorkoutsAction.StartLoading(id))
                viewModelScope.launch {
                    try {
                        service.initialize()
                        service.refresh()
                        // Подписчик уже получает каждое изменение из Flow.
                        dispatch(WorkoutsAction.DataLoaded(id, state.value.workouts))
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Timber.e(error, "Refresh failed")
                        dispatch(WorkoutsAction.LoadFailed(id))
                        messages.send("Сеть недоступна. Показываем сохранённые тренировки")
                    }
                }
            }
            is WorkoutsAction.Save -> perform { service.save(action.item) }
            is WorkoutsAction.Delete -> perform { service.delete(action.uid) }
            is WorkoutsAction.ToggleDone -> perform { service.toggle(action.uid) }
            is WorkoutsAction.StartLoading,
            is WorkoutsAction.DataLoaded,
            is WorkoutsAction.LoadFailed,
            is WorkoutsAction.FilterChanged -> Unit
        }
    }

    private fun perform(operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.e(error, "Operation failed")
                messages.send(error.message ?: "Ошибка синхронизации")
            }
        }
    }
}
