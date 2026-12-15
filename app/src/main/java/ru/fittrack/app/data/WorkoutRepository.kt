package ru.fittrack.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.fittrack.app.model.Workout

interface WorkoutRepository {
    fun observeWorkouts(): Flow<List<Workout>>
    suspend fun initialize()
    suspend fun get(uid: String): Workout?
    suspend fun save(item: Workout)
    suspend fun delete(uid: String)
    suspend fun refreshFromBackend()
}

/** Локальный кэш — источник правды. Ошибка сети НЕ откатывает сохранение. */
class CachedWorkoutRepository(
    private val cache: WorkoutCache,
    private val api: FakeWorkoutApi
) : WorkoutRepository {
    private val initMutex = Mutex()
    private var initialized = false
    private val workouts = MutableStateFlow<List<Workout>>(emptyList())

    override fun observeWorkouts(): Flow<List<Workout>> = workouts.asStateFlow()

    override suspend fun initialize() {
        initMutex.withLock {
            if (!initialized) {
                workouts.value = cache.loadAll()
                initialized = true
            }
        }
    }

    override suspend fun get(uid: String): Workout? {
        initialize()
        return cache.get(uid)
    }

    override suspend fun save(item: Workout) {
        initialize()
        cache.put(item) // Данные надёжно сохранены ДО обращения к сети.
        workouts.value = cache.loadAll()
        api.send(item)
    }

    override suspend fun delete(uid: String) {
        initialize()
        cache.delete(uid)
        workouts.value = cache.loadAll()
        api.delete(uid)
    }

    override suspend fun refreshFromBackend() {
        initialize()
        api.fetch() // Сейчас фиктивный сервер; не перезаписываем локальные данные.
    }
}
