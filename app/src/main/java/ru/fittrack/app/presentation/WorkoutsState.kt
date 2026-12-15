package ru.fittrack.app.presentation

import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType

/** У загрузки ровно один статус: невозможные сочетания флагов исключены. */
sealed interface RefreshStatus {
    data object Idle : RefreshStatus
    data object Loading : RefreshStatus
    data class Failed(val reason: String) : RefreshStatus
}

data class WorkoutsState(
    val workouts: List<Workout> = emptyList(),
    val selectedType: WorkoutType? = null,
    val refreshStatus: RefreshStatus = RefreshStatus.Idle,
    val activeRequestId: Long = 0L,
    val pendingCount: Int = 0,
    val onlineEnabled: Boolean = false
) {
    val visible: List<Workout>
        get() = workouts.filter { selectedType == null || it.type == selectedType }
    val completedCount: Int get() = workouts.count(Workout::isDone)
}

/** Действия выражают изменения домена, не клики или детали UI. */
sealed interface WorkoutsAction {
    data class StartLoading(val requestId: Long) : WorkoutsAction
    data class RefreshCompleted(val requestId: Long) : WorkoutsAction
    data class LoadFailed(val requestId: Long, val reason: String) : WorkoutsAction
    data class LocalChanged(val items: List<Workout>) : WorkoutsAction
    data class PendingChanged(val count: Int) : WorkoutsAction
    data class FilterChanged(val type: WorkoutType?) : WorkoutsAction
    data class Save(val item: Workout) : WorkoutsAction
    data class Delete(val uid: String) : WorkoutsAction
    data class ToggleDone(val uid: String) : WorkoutsAction
    data object Refresh : WorkoutsAction
}

/** Чистая функция без Android, сети и диска; покрыта unit-тестами. */
fun reduceWorkouts(state: WorkoutsState, action: WorkoutsAction): WorkoutsState = when (action) {
    is WorkoutsAction.StartLoading -> state.copy(
        refreshStatus = RefreshStatus.Loading, activeRequestId = action.requestId
    )
    is WorkoutsAction.RefreshCompleted -> if (action.requestId == state.activeRequestId) {
        state.copy(refreshStatus = RefreshStatus.Idle)
    } else state
    is WorkoutsAction.LoadFailed -> if (action.requestId == state.activeRequestId) {
        state.copy(refreshStatus = RefreshStatus.Failed(action.reason))
    } else state
    is WorkoutsAction.LocalChanged -> state.copy(workouts = action.items)
    is WorkoutsAction.PendingChanged -> state.copy(pendingCount = action.count)
    is WorkoutsAction.FilterChanged -> state.copy(selectedType = action.type)
    is WorkoutsAction.Save, is WorkoutsAction.Delete,
    is WorkoutsAction.ToggleDone, WorkoutsAction.Refresh -> state
}
