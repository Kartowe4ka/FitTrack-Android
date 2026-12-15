package ru.fittrack.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import ru.fittrack.app.data.local.RoomWorkoutStore
import ru.fittrack.app.data.local.toDomain
import ru.fittrack.app.data.remote.CourseBackend
import ru.fittrack.app.data.remote.toNetworkDto
import ru.fittrack.app.data.remote.toWorkoutOrNull
import ru.fittrack.app.model.Workout
import timber.log.Timber
import java.io.IOException

interface WorkoutRepository {
    val onlineEnabled: Boolean
    fun observeWorkouts(): Flow<List<Workout>>
    fun observePendingCount(): Flow<Int>
    suspend fun initialize()
    suspend fun get(uid: String): Workout?
    suspend fun save(item: Workout)
    suspend fun delete(uid: String)
    suspend fun refreshFromBackend()
}

/**
 * Оффлайн-first: Room отдаёт данные сразу, сеть — второй источник.
 * Все HTTP-операции сериализованы, ревизии обновляются строго по очереди.
 * Новые локальные правки не перетираются ответом старого запроса.
 */
class CachedWorkoutRepository(
    private val cache: RoomWorkoutStore,
    private val api: CourseBackend?,
    private val deviceId: String,
    private val legacyImporter: suspend () -> Unit = {}
) : WorkoutRepository {
    override val onlineEnabled: Boolean = api != null
    private val networkMutex = Mutex()
    private val initializeMutex = Mutex()
    private var initialized = false
    private var revision: Long? = null
    private var knownServerIds: MutableSet<String> = mutableSetOf()

    override fun observeWorkouts(): Flow<List<Workout>> = cache.observe()
    override fun observePendingCount(): Flow<Int> = cache.observePendingCount()
    override suspend fun initialize() {
        initializeMutex.withLock {
            if (!initialized) {
                legacyImporter()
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
        cache.put(item) // локально сохраняем ДО сети; последующие изменения допустимы
        if (api != null) networkMutex.withLock { synchronizePendingLocked(api) }
    }

    override suspend fun delete(uid: String) {
        initialize()
        cache.delete(uid) // tombstone: исключается из UI, пока сервер не подтвердил удаление
        if (api != null) networkMutex.withLock { synchronizePendingLocked(api) }
    }

    override suspend fun refreshFromBackend() {
        initialize()
        if (api == null) return // режим без токена — автономный, без фиктивных HTTP-ответов
        networkMutex.withLock {
            fetchLocked(api)
            synchronizePendingLocked(api)
        }
    }

    private suspend fun fetchLocked(backend: CourseBackend) {
        val response = backend.list()
        require(response.revision >= 0) { "Negative server revision" }
        val all = response.objects.mapNotNull { it.toWorkoutOrNull() }
        cache.replaceCleanFromServer(all)
        knownServerIds = all.mapTo(mutableSetOf()) { it.uid }
        revision = response.revision
        Timber.i("Loaded %s workouts, revision=%s", all.size, revision)
    }

    private suspend fun synchronizePendingLocked(backend: CourseBackend) {
        if (revision == null) fetchLocked(backend)
        var conflicted = false
        while (true) {
            val pending = cache.pending()
            if (pending.isEmpty()) return
            var retryAfterConflict = false
            for (row in pending) {
                try {
                    val currentRevision = revision ?: throw IOException("Unknown server revision")
                    if (row.deleted) {
                        if (row.uid in knownServerIds) {
                            val answer = backend.remove(row.uid, currentRevision)
                            revision = answer.revision
                            knownServerIds.remove(row.uid)
                        }
                        cache.acknowledgeDelete(row.uid, row.localVersion)
                    } else {
                        val body = row.toDomain().toNetworkDto(deviceId)
                        val answer = if (row.uid in knownServerIds) {
                            backend.update(row.uid, currentRevision, body)
                        } else {
                            backend.create(currentRevision, body)
                        }
                        revision = answer.revision
                        knownServerIds.add(row.uid)
                        cache.acknowledgeSave(row.uid, row.localVersion)
                    }
                } catch (error: HttpException) {
                    if (error.code() == 400 && !conflicted &&
                        error.response()?.errorBody()?.string()?.contains("unsynchronizedData") == true) {
                        // Другой клиент изменил ревизию: загружаем новую и переигрываем свои dirty-записи.
                        conflicted = true
                        retryAfterConflict = true
                        fetchLocked(backend)
                        break
                    }
                    Timber.e(error, "Remote mutation rejected")
                    throw error
                }
            }
            if (retryAfterConflict) continue
            // Если пользователь поправил запись во время запроса, версия осталась dirty.
            // Снова пройдём очередь с новой версией, но без отката других записей.
            if (cache.pending().isEmpty()) return
            if (conflicted) { // Прерываем только если прогресса совсем нет.
                throw IOException("Sync could not settle; local changes remain on device")
            }
        }
    }
}
