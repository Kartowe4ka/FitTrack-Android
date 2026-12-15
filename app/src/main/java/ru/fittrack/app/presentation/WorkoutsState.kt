package ru.fittrack.app.presentation

import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType

data class WorkoutsState(
    val workouts: List<Workout> = emptyList(),
    val selectedType: WorkoutType? = null,
    val isLoading: Boolean = false
) {
    val visible: List<Workout> get() = workouts.filter { selectedType == null || it.type == selectedType }
    val completedCount: Int get() = workouts.count { it.isDone }
}
