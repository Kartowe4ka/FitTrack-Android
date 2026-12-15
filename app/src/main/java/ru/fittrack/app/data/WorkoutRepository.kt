package ru.fittrack.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.fittrack.app.model.Workout

interface WorkoutRepository {
    fun observeWorkouts(): Flow<List<Workout>>
    suspend fun initialize()
    suspend fun get(uid: String): Workout?
    suspend fun save(item: Workout)
    suspend fun delete(uid: String)
    suspend fun refreshFromBackend()
}

/** ДЗ 5: репозиторий скрывает файловое хранилище за интерфейсом. */
class CachedWorkoutRepository(private val cache: WorkoutCache) : WorkoutRepository {
    private val workouts = MutableStateFlow<List<Workout>>(emptyList())
    override fun observeWorkouts(): Flow<List<Workout>> = workouts.asStateFlow()
    override suspend fun initialize() { workouts.value = cache.loadAll() }
    override suspend fun get(uid: String): Workout? = cache.get(uid)
    override suspend fun save(item: Workout) { cache.put(item); workouts.value = cache.loadAll() }
    override suspend fun delete(uid: String) { cache.delete(uid); workouts.value = cache.loadAll() }
    override suspend fun refreshFromBackend() { initialize() }
}
