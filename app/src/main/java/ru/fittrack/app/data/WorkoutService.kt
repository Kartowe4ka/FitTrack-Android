package ru.fittrack.app.data

import kotlinx.coroutines.flow.Flow
import ru.fittrack.app.model.Workout

/** Бизнес-операции не знают о Compose и Android. */
class WorkoutService(private val repository: WorkoutRepository) {
    val onlineEnabled: Boolean get() = repository.onlineEnabled
    fun observePendingCount(): Flow<Int> = repository.observePendingCount()
    fun observe(): Flow<List<Workout>> = repository.observeWorkouts()
    suspend fun initialize() = repository.initialize()
    suspend fun refresh() = repository.refreshFromBackend()
    suspend fun find(uid: String): Workout? = repository.get(uid)
    suspend fun save(workout: Workout) = repository.save(workout)
    suspend fun delete(uid: String) = repository.delete(uid)

    suspend fun toggle(uid: String) {
        val current = find(uid) ?: return
        save(current.copy(isDone = !current.isDone))
    }
}
