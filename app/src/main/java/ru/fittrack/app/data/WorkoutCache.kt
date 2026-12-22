package ru.fittrack.app.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutJson
import ru.fittrack.app.model.json
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant

/**
 * HW7 file cache. A single atomic snapshot contains both workouts and their sync status.
 * Clean records follow the server; dirty upserts and deletion tombstones survive restarts.
 * Room is intentionally not used until HW8.
 */
class WorkoutCache(
    private val file: File,
    private val legacyFile: File? = null,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    data class CachedRow(
        val workout: Workout,
        val dirty: Boolean,
        val deleted: Boolean,
        val localVersion: Long
    ) {
        val uid: String get() = workout.uid
    }

    private val mutex = Mutex()
    private val rows = LinkedHashMap<String, CachedRow>()
    private var loaded = false

    private fun loadIfNeeded() {
        if (loaded) return
        if (file.exists()) {
            val document = JSONObject(file.readText(Charsets.UTF_8))
            require(document.getInt("version") == 1) { "Unknown cache format" }
            val records = document.getJSONArray("records")
            for (index in 0 until records.length()) {
                val record = records.getJSONObject(index)
                val workout = WorkoutJson.parse(record.getJSONObject("workout"))
                    ?: error("Invalid workout in cache at index $index")
                require(!rows.containsKey(workout.uid)) { "Duplicate uid in local cache" }
                rows[workout.uid] = CachedRow(
                    workout = workout,
                    dirty = record.getBoolean("dirty"),
                    deleted = record.getBoolean("deleted"),
                    localVersion = record.getLong("localVersion")
                )
            }
        } else if (legacyFile?.exists() == true) {
            // Old JSON-only workouts have no acknowledgement from this server.
            // Treat them as pending rather than deleting them on the first GET.
            val legacy = FileStorage(legacyFile)
            legacy.load()
            for (workout in legacy.items) {
                rows[workout.uid] = CachedRow(workout, dirty = true, deleted = false, localVersion = 1)
            }
            persist(rows)
        }
        loaded = true
    }

    private fun persist(snapshot: Map<String, CachedRow>) {
        val records = JSONArray()
        for (row in snapshot.values) {
            records.put(JSONObject().apply {
                put("workout", row.workout.json)
                put("dirty", row.dirty)
                put("deleted", row.deleted)
                put("localVersion", row.localVersion)
            })
        }
        val document = JSONObject().put("version", 1).put("records", records)
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(document.toString(), Charsets.UTF_8)
        try {
            Files.move(
                temp.toPath(), file.toPath(),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun commit(snapshot: LinkedHashMap<String, CachedRow>) {
        // Only publish the in-memory state if the durable write succeeds.
        persist(snapshot)
        rows.clear()
        rows.putAll(snapshot)
    }

    suspend fun loadAll(): List<Workout> = withContext(io) {
        mutex.withLock {
            loadIfNeeded()
            rows.values.filterNot(CachedRow::deleted).map(CachedRow::workout)
        }
    }

    suspend fun get(uid: String): Workout? = withContext(io) {
        mutex.withLock { loadIfNeeded(); rows[uid]?.takeUnless(CachedRow::deleted)?.workout }
    }

    suspend fun pending(): List<CachedRow> = withContext(io) {
        mutex.withLock { loadIfNeeded(); rows.values.filter(CachedRow::dirty).toList() }
    }

    suspend fun current(uid: String): CachedRow? = withContext(io) {
        mutex.withLock { loadIfNeeded(); rows[uid] }
    }

    suspend fun put(item: Workout) = withContext(io) {
        mutex.withLock {
            loadIfNeeded()
            val previous = rows[item.uid]
            val now = Instant.now()
            val nextWorkout = item.copy(
                createdAt = previous?.workout?.createdAt ?: item.createdAt,
                changedAt = now
            )
            val snapshot = LinkedHashMap(rows)
            snapshot[item.uid] = CachedRow(
                workout = nextWorkout,
                dirty = true,
                deleted = false,
                localVersion = (previous?.localVersion ?: 0L) + 1L
            )
            commit(snapshot)
        }
    }

    suspend fun delete(uid: String) = withContext(io) {
        mutex.withLock {
            loadIfNeeded()
            val existing = rows[uid] ?: return@withLock
            val snapshot = LinkedHashMap(rows)
            snapshot[uid] = existing.copy(
                dirty = true,
                deleted = true,
                localVersion = existing.localVersion + 1L
            )
            commit(snapshot)
        }
    }

    /** The server is authoritative for CLEAN data; local pending changes take priority. */
    suspend fun replaceCleanFromServer(remote: List<Workout>) = withContext(io) {
        mutex.withLock {
            loadIfNeeded()
            val snapshot = LinkedHashMap<String, CachedRow>()
            for (workout in remote) {
                val old = rows[workout.uid]
                if (old?.dirty != true) {
                    snapshot[workout.uid] = CachedRow(
                        workout = workout,
                        dirty = false,
                        deleted = false,
                        localVersion = old?.localVersion ?: 0L
                    )
                }
            }
            for ((uid, row) in rows) {
                if (row.dirty) snapshot[uid] = row
            }
            commit(snapshot)
        }
    }

    /** Ignore an old response if a newer local edit occurred while HTTP was in flight. */
    suspend fun acknowledgeSave(uid: String, sentVersion: Long) = withContext(io) {
        mutex.withLock {
            loadIfNeeded()
            val row = rows[uid] ?: return@withLock
            if (row.localVersion != sentVersion || row.deleted || !row.dirty) return@withLock
            val snapshot = LinkedHashMap(rows)
            snapshot[uid] = row.copy(dirty = false)
            commit(snapshot)
        }
    }

    suspend fun acknowledgeDelete(uid: String, sentVersion: Long) = withContext(io) {
        mutex.withLock {
            loadIfNeeded()
            val row = rows[uid] ?: return@withLock
            if (row.localVersion != sentVersion || !row.deleted || !row.dirty) return@withLock
            val snapshot = LinkedHashMap(rows)
            snapshot.remove(uid)
            commit(snapshot)
        }
    }
}
