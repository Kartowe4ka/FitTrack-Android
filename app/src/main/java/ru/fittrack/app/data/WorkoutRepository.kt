package ru.fittrack.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.fittrack.app.data.remote.CourseBackend
import ru.fittrack.app.data.remote.toNetworkDto
import ru.fittrack.app.data.remote.toWorkoutOrNull
import ru.fittrack.app.model.Workout

interface WorkoutRepository {
    fun observeWorkouts(): Flow<List<Workout>>
    suspend fun initialize()
    suspend fun get(uid: String): Workout?
    suspend fun save(item: Workout)
    suspend fun delete(uid: String)
    suspend fun refreshFromBackend()
}

/** ДЗ 7: реальный HTTP вместо FakeWorkoutApi. Локальные данные доступны офлайн. */
class CachedWorkoutRepository(
    private val cache: WorkoutCache,
    private val backend: CourseBackend?,
    private val deviceId: String
) : WorkoutRepository {
    private val lock = Mutex()
    private val state = MutableStateFlow<List<Workout>>(emptyList())
    private var revision: Long? = null
    private var serverIds: Set<String> = emptySet()
    override fun observeWorkouts(): Flow<List<Workout>> = state.asStateFlow()
    override suspend fun initialize() { state.value = cache.loadAll() }
    override suspend fun get(uid: String): Workout? = cache.get(uid)
    override suspend fun save(item: Workout) {
        cache.put(item)
        state.value = cache.loadAll()
        backend?.let { api -> lock.withLock {
            ensureRevision(api)
            val current = revision ?: error("Missing server revision")
            val response = if (item.uid in serverIds) api.update(item.uid, current, item.toNetworkDto(deviceId))
                else api.create(current, item.toNetworkDto(deviceId))
            revision = response.revision
            serverIds = serverIds + item.uid
        } }
    }
    override suspend fun delete(uid: String) {
        cache.delete(uid)
        state.value = cache.loadAll()
        backend?.let { api -> lock.withLock {
            ensureRevision(api)
            if (uid in serverIds) {
                revision = api.remove(uid, revision ?: error("Missing revision")).revision
                serverIds = serverIds - uid
            }
        } }
    }
    private suspend fun ensureRevision(api: CourseBackend) {
        if (revision == null) {
            val result = api.list()
            revision = result.revision
            serverIds = result.objects.mapNotNull { it.toWorkoutOrNull()?.uid }.toSet()
        }
    }
    override suspend fun refreshFromBackend() {
        val api = backend ?: return
        lock.withLock {
            val response = api.list()
            revision = response.revision
            val remote = response.objects.mapNotNull { it.toWorkoutOrNull() }
            serverIds = remote.mapTo(mutableSetOf()) { it.uid }
            // Не удаляем локальные записи при чтении: они могут быть не синхронизированы.
            val local = cache.loadAll()
            val localIds = local.mapTo(mutableSetOf()) { it.uid }
            val merged = local + remote.filterNot { it.uid in localIds }
            cache.saveAll(merged)
            state.value = cache.loadAll()
        }
    }
}
