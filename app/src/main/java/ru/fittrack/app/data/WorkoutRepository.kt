package ru.fittrack.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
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

/**
 * HW7: local edits are persisted before network calls, including delete tombstones.
 * All network operations share one revision. A single revision conflict triggers a
 * fresh GET followed by a retry of the pending mutation with the new revision.
 */
class CachedWorkoutRepository(
    private val cache: WorkoutCache,
    private val backend: CourseBackend?,
    private val deviceId: String
) : WorkoutRepository {
    private val networkMutex = Mutex()
    private val state = MutableStateFlow<List<Workout>>(emptyList())
    private var revision: Long? = null
    private var serverIds: Set<String> = emptySet()

    override fun observeWorkouts(): Flow<List<Workout>> = state.asStateFlow()

    override suspend fun initialize() {
        publishLocal()
    }

    override suspend fun get(uid: String): Workout? = cache.get(uid)

    override suspend fun save(item: Workout) {
        cache.put(item)
        publishLocal()
        backend?.let { api -> networkMutex.withLock { synchronizePendingLocked(api) } }
    }

    override suspend fun delete(uid: String) {
        cache.delete(uid)
        publishLocal()
        backend?.let { api -> networkMutex.withLock { synchronizePendingLocked(api) } }
    }

    override suspend fun refreshFromBackend() {
        val api = backend ?: return
        networkMutex.withLock {
            fetchLocked(api)
            synchronizePendingLocked(api)
        }
    }

    private suspend fun publishLocal() {
        state.value = cache.loadAll()
    }

    private suspend fun fetchLocked(api: CourseBackend) {
        val response = api.list()
        require(response.revision >= 0L) { "Invalid server revision" }
        val remote = response.objects.mapNotNull { it.toWorkoutOrNull() }
        require(remote.map(Workout::uid).distinct().size == remote.size) { "Duplicate remote uid" }

        // The entire remote snapshot replaces all CLEAN records. Local dirty
        // upserts and deletion tombstones are retained, even if GET is older.
        cache.replaceCleanFromServer(remote)
        revision = response.revision
        serverIds = remote.mapTo(mutableSetOf()) { it.uid }
        publishLocal()
    }

    private fun isRevisionConflict(error: HttpException): Boolean {
        if (error.code() == 409) return true
        if (error.code() != 400) return false
        val description = error.response()?.errorBody()?.string().orEmpty()
        return description.contains("unsynchronizedData", ignoreCase = true)
    }

    private suspend fun synchronizePendingLocked(api: CourseBackend) {
        if (revision == null) fetchLocked(api)

        var retriesAfterRevisionConflict = 0
        while (true) {
            val rows = cache.pending()
            if (rows.isEmpty()) return
            var restartAfterConflict = false
            var sentSomething = false

            for (queued in rows) {
                // The user may have edited the same record after we took the snapshot.
                val current = cache.current(queued.uid)
                if (current == null || !current.dirty || current.localVersion != queued.localVersion) continue

                try {
                    val expectedRevision = revision ?: error("Missing server revision")
                    if (queued.deleted) {
                        if (queued.uid in serverIds) {
                            val answer = api.remove(queued.uid, expectedRevision)
                            revision = answer.revision
                            serverIds = serverIds - queued.uid
                        }
                        cache.acknowledgeDelete(queued.uid, queued.localVersion)
                    } else {
                        val payload = queued.workout.toNetworkDto(deviceId)
                        val answer = if (queued.uid in serverIds) {
                            api.update(queued.uid, expectedRevision, payload)
                        } else {
                            api.create(expectedRevision, payload)
                        }
                        revision = answer.revision
                        serverIds = serverIds + queued.uid
                        cache.acknowledgeSave(queued.uid, queued.localVersion)
                    }
                    sentSomething = true
                } catch (error: HttpException) {
                    if (isRevisionConflict(error) && retriesAfterRevisionConflict == 0) {
                        retriesAfterRevisionConflict++
                        // Re-read the current revision, then retry pending changes.
                        // No pending local data is discarded by this GET.
                        fetchLocked(api)
                        restartAfterConflict = true
                        break
                    }
                    // Any other error is propagated. The pending queue is still on disk.
                    throw error
                }
            }
            publishLocal()
            if (restartAfterConflict) continue
            if (cache.pending().isEmpty()) return
            // Prevent a busy-loop if a local change was replaced continuously.
            if (!sentSomething) error("No progress while synchronizing pending workouts")
        }
    }
}
