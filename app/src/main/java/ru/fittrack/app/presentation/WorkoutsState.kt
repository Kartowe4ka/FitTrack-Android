package ru.fittrack.app.presentation

import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType

/** Единый источник состояния главного экрана. */
data class WorkoutsState(
    val workouts: List<Workout> = emptyList(),
    val selectedType: WorkoutType? = null,
    val isLoading: Boolean = false,
    val activeRequestId: Long = 0L
) {
    val visible: List<Workout>
        get() = workouts.filter { selectedType == null || it.type == selectedType }
    val completedCount: Int get() = workouts.count { it.isDone }
}

/** Все внешние воздействия описаны действиями. */
sealed interface WorkoutsAction {
    data class StartLoading(val requestId: Long) : WorkoutsAction
    data class DataLoaded(val requestId: Long, val items: List<Workout>) : WorkoutsAction
    data class LoadFailed(val requestId: Long) : WorkoutsAction
    data class FilterChanged(val type: WorkoutType?) : WorkoutsAction
    data class Save(val item: Workout) : WorkoutsAction
    data class Delete(val uid: String) : WorkoutsAction
    data class ToggleDone(val uid: String) : WorkoutsAction
    data object Refresh : WorkoutsAction
}

/** Чистая функция: нет ни файлов, ни сети, ни корутин. */
fun reduceWorkouts(state: WorkoutsState, action: WorkoutsAction): WorkoutsState = when (action) {
    is WorkoutsAction.StartLoading -> state.copy(
        isLoading = true, activeRequestId = action.requestId
    )
    is WorkoutsAction.DataLoaded -> if (action.requestId == state.activeRequestId) {
        state.copy(isLoading = false, workouts = action.items)
    } else state
    is WorkoutsAction.LoadFailed -> if (action.requestId == state.activeRequestId) {
        state.copy(isLoading = false)
    } else state
    is WorkoutsAction.FilterChanged -> state.copy(selectedType = action.type)
    is WorkoutsAction.Save -> state
    is WorkoutsAction.Delete -> state
    is WorkoutsAction.ToggleDone -> state
    WorkoutsAction.Refresh -> state
}
